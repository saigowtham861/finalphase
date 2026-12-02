package com.foodapp.delivery.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "deliveries")
public class Delivery {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_id", nullable = false) private Long orderId;
    @Column(name = "partner_id") private Long partnerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private DeliveryStatus status;
    @Column(name = "offered_partner_id") private Long offeredPartnerId;
    @Column(name = "offered_at") private LocalDateTime offeredAt;
    @Column(name = "tried_partners", length = 500) private String triedPartners;
    @Column(name = "pickup_lat", nullable = false, precision = 9, scale = 6) private BigDecimal pickupLat;
    @Column(name = "pickup_lng", nullable = false, precision = 9, scale = 6) private BigDecimal pickupLng;
    @Column(name = "drop_lat", nullable = false, precision = 9, scale = 6) private BigDecimal dropLat;
    @Column(name = "drop_lng", nullable = false, precision = 9, scale = 6) private BigDecimal dropLng;
    @Column(name = "delivery_fee", nullable = false, precision = 10, scale = 2) private BigDecimal deliveryFee;
    @Column(name = "assigned_at") private LocalDateTime assignedAt;
    @Column(name = "picked_at") private LocalDateTime pickedAt;
    @Column(name = "delivered_at") private LocalDateTime deliveredAt;
    @Version private int version;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long v) { this.orderId = v; }
    public Long getPartnerId() { return partnerId; }
    public void setPartnerId(Long v) { this.partnerId = v; }
    public DeliveryStatus getStatus() { return status; }
    public void setStatus(DeliveryStatus v) { this.status = v; }
    public Long getOfferedPartnerId() { return offeredPartnerId; }
    public void setOfferedPartnerId(Long v) { this.offeredPartnerId = v; }
    public LocalDateTime getOfferedAt() { return offeredAt; }
    public void setOfferedAt(LocalDateTime v) { this.offeredAt = v; }
    public String getTriedPartners() { return triedPartners; }
    public void setTriedPartners(String v) { this.triedPartners = v; }
    public BigDecimal getPickupLat() { return pickupLat; }
    public void setPickupLat(BigDecimal v) { this.pickupLat = v; }
    public BigDecimal getPickupLng() { return pickupLng; }
    public void setPickupLng(BigDecimal v) { this.pickupLng = v; }
    public BigDecimal getDropLat() { return dropLat; }
    public void setDropLat(BigDecimal v) { this.dropLat = v; }
    public BigDecimal getDropLng() { return dropLng; }
    public void setDropLng(BigDecimal v) { this.dropLng = v; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public void setDeliveryFee(BigDecimal v) { this.deliveryFee = v; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime v) { this.assignedAt = v; }
    public LocalDateTime getPickedAt() { return pickedAt; }
    public void setPickedAt(LocalDateTime v) { this.pickedAt = v; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime v) { this.deliveredAt = v; }
}
