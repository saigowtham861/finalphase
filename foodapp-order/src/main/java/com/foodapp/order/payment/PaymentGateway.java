package com.foodapp.order.payment;

import java.math.BigDecimal;

public interface PaymentGateway {
    String name();

    /** Public key the client SDK needs (e.g. Razorpay key id). */
    String publicKey();

    GatewayOrder createOrder(Long orderId, BigDecimal amount);

    void refund(String providerPaymentId, BigDecimal amount);

    record GatewayOrder(String providerOrderId) {}
}
