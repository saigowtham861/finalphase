package com.foodapp.order.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class FoodOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "restaurant_id", nullable = false) private Long restaurantId;
    @Column(name = "address_id", nullable = false) private Long addressId;
    @Column(name = "delivery_address", nullable = false, length = 600) private String deliveryAddress;
    @Column(name = "delivery_lat", nullable = false, precision = 9, scale = 6) private BigDecimal deliveryLat;
    @Column(name = "delivery_lng", nullable = false, precision = 9, scale = 6) private BigDecimal deliveryLng;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private OrderStatus status;
    @Enumerated(EnumType.STRING) @Column(name = "payment_method", nullable = false, length = 10) private PaymentMethod paymentMethod;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal subtotal;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal tax;
    @Column(name = "delivery_fee", nullable = false, precision = 10, scale = 2) private BigDecimal deliveryFee;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal discount;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal total;
    @Column(name = "coupon_id") private Long couponId;
    @Column(name = "coupon_code", length = 30) private String couponCode;
    @Column(name = "idempotency_key", length = 64) private String idempotencyKey;
    @Version private int version;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long v) { this.userId = v; }
    public Long getRestaurantId() { return restaurantId; }
    public void setRestaurantId(Long v) { this.restaurantId = v; }
    public Long getAddressId() { return addressId; }
    public void setAddressId(Long v) { this.addressId = v; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String v) { this.deliveryAddress = v; }
    public BigDecimal getDeliveryLat() { return deliveryLat; }
    public void setDeliveryLat(BigDecimal v) { this.deliveryLat = v; }
    public BigDecimal getDeliveryLng() { return deliveryLng; }
    public void setDeliveryLng(BigDecimal v) { this.deliveryLng = v; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus v) { this.status = v; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod v) { this.paymentMethod = v; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal v) { this.subtotal = v; }
    public BigDecimal getTax() { return tax; }
    public void setTax(BigDecimal v) { this.tax = v; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public void setDeliveryFee(BigDecimal v) { this.deliveryFee = v; }
    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal v) { this.discount = v; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal v) { this.total = v; }
    public Long getCouponId() { return couponId; }
    public void setCouponId(Long v) { this.couponId = v; }
    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String v) { this.couponCode = v; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String v) { this.idempotencyKey = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
