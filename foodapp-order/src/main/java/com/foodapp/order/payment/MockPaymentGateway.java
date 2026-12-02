package com.foodapp.order.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/** Default gateway for local development: no network calls. Confirm via POST /api/v1/payments/mock/{orderId}/confirm. */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {
    private static final Logger log = LoggerFactory.getLogger(MockPaymentGateway.class);

    @Override public String name() { return "mock"; }
    @Override public String publicKey() { return "mock_key"; }

    @Override
    public GatewayOrder createOrder(Long orderId, BigDecimal amount) {
        return new GatewayOrder("mock_order_" + orderId + "_" + UUID.randomUUID().toString().substring(0, 8));
    }

    @Override
    public void refund(String providerPaymentId, BigDecimal amount) {
        log.info("MOCK REFUND of {} for payment {}", amount, providerPaymentId);
    }
}
