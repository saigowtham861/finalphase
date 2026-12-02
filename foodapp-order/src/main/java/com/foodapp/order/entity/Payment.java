package com.foodapp.order.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_id", nullable = false) private Long orderId;
    @Column(nullable = false, length = 20) private String provider;
    @Column(name = "provider_order_id", length = 100) private String providerOrderId;
    @Column(name = "provider_payment_id", length = 100) private String providerPaymentId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private PaymentMethod method;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private PaymentStatus status;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long v) { this.orderId = v; }
    public String getProvider() { return provider; }
    public void setProvider(String v) { this.provider = v; }
    public String getProviderOrderId() { return providerOrderId; }
    public void setProviderOrderId(String v) { this.providerOrderId = v; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public void setProviderPaymentId(String v) { this.providerPaymentId = v; }
    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod v) { this.method = v; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus v) { this.status = v; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal v) { this.amount = v; }
}
