package com.foodapp.order.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodapp.common.ApiException;
import com.foodapp.order.dto.OrderDtos.OrderResponse;
import com.foodapp.order.entity.*;
import com.foodapp.order.payment.PaymentGateway;
import com.foodapp.order.payment.PaymentSignature;
import com.foodapp.order.repo.FoodOrderRepository;
import com.foodapp.order.repo.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;

/** Handles payment confirmation (gateway webhook or mock confirm). All handlers are idempotent. */
@Service
public class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;
    private final FoodOrderRepository orders;
    private final OrderService orderService;
    private final PaymentGateway gateway;
    private final ObjectMapper mapper;
    private final String webhookSecret;

    public PaymentService(PaymentRepository payments, FoodOrderRepository orders, OrderService orderService,
                          PaymentGateway gateway, ObjectMapper mapper,
                          @Value("${app.payment.razorpay.webhook-secret:}") String webhookSecret) {
        this.payments = payments;
        this.orders = orders;
        this.orderService = orderService;
        this.gateway = gateway;
        this.mapper = mapper;
        this.webhookSecret = webhookSecret;
    }

    @Transactional
    public void handleWebhook(String body, String signature) {
        if ("mock".equals(gateway.name())) throw ApiException.badRequest("Webhook is not used in mock payment mode");
        if (!PaymentSignature.verify(body, signature, webhookSecret)) throw ApiException.unauthorized("Invalid webhook signature");
        try {
            JsonNode root = mapper.readTree(body);
            String event = root.path("event").asText();
            JsonNode pay = root.path("payload").path("payment").path("entity");
            String providerOrderId = pay.path("order_id").asText();
            String providerPaymentId = pay.path("id").asText();
            if (providerOrderId.isBlank()) return;
            switch (event) {
                case "payment.captured", "order.paid" -> onCaptured(providerOrderId, providerPaymentId);
                case "payment.failed" -> onFailed(providerOrderId);
                default -> log.debug("Ignoring webhook event {}", event);
            }
        } catch (IOException e) {
            throw ApiException.badRequest("Invalid webhook payload");
        }
    }

    @Transactional
    public OrderResponse mockConfirm(Long userId, Long orderId, boolean success) {
        if (!"mock".equals(gateway.name())) throw ApiException.notFound("Not available");
        orders.findByIdAndUserId(orderId, userId).orElseThrow(() -> ApiException.notFound("Order not found"));
        Payment p = payments.findByOrderId(orderId).orElseThrow(() -> ApiException.notFound("Payment not found"));
        if (p.getMethod() != PaymentMethod.ONLINE) throw ApiException.badRequest("Not an online payment");
        if (success) onCaptured(p.getProviderOrderId(), "mock_pay_" + orderId);
        else onFailed(p.getProviderOrderId());
        return orderService.get(userId, orderId);
    }

    @Transactional
    public void onCaptured(String providerOrderId, String providerPaymentId) {
        Payment p = payments.findByProviderOrderId(providerOrderId)
                .orElseThrow(() -> ApiException.notFound("Payment not found"));
        if (p.getStatus() == PaymentStatus.PAID || p.getStatus() == PaymentStatus.REFUNDED) return;   // idempotent
        p.setStatus(PaymentStatus.PAID);
        p.setProviderPaymentId(providerPaymentId);
        payments.save(p);

        FoodOrder o = orders.findById(p.getOrderId()).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (o.getStatus() == OrderStatus.PAYMENT_PENDING) {
            orderService.transition(o, OrderStatus.PLACED, Actor.SYSTEM, null, "Payment received");
        } else {
            // Paid after the order was cancelled / failed: return the money.
            try {
                gateway.refund(providerPaymentId, p.getAmount());
                p.setStatus(PaymentStatus.REFUNDED);
                payments.save(p);
            } catch (RuntimeException e) {
                log.error("Late-payment refund failed for order {}", o.getId(), e);
            }
        }
    }

    @Transactional
    public void onFailed(String providerOrderId) {
        Payment p = payments.findByProviderOrderId(providerOrderId)
                .orElseThrow(() -> ApiException.notFound("Payment not found"));
        if (p.getStatus() != PaymentStatus.CREATED) return;
        p.setStatus(PaymentStatus.FAILED);
        payments.save(p);
        FoodOrder o = orders.findById(p.getOrderId()).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (o.getStatus() == OrderStatus.PAYMENT_PENDING) {
            orderService.transition(o, OrderStatus.PAYMENT_FAILED, Actor.SYSTEM, null, "Payment failed");
        }
    }
}
