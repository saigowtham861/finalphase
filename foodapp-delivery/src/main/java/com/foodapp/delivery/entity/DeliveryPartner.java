package com.foodapp.delivery.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "delivery_partners")
public class DeliveryPartner {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "vehicle_type", nullable = false, length = 20) private String vehicleType;
    @Column(name = "vehicle_number", nullable = false, length = 20) private String vehicleNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private PartnerStatus status = PartnerStatus.OFFLINE;
    @Column(name = "last_lat", precision = 9, scale = 6) private BigDecimal lastLat;
    @Column(name = "last_lng", precision = 9, scale = 6) private BigDecimal lastLng;
    @Column(name = "last_seen") private LocalDateTime lastSeen;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long v) { this.userId = v; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String v) { this.vehicleType = v; }
    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String v) { this.vehicleNumber = v; }
    public PartnerStatus getStatus() { return status; }
    public void setStatus(PartnerStatus v) { this.status = v; }
    public BigDecimal getLastLat() { return lastLat; }
    public void setLastLat(BigDecimal v) { this.lastLat = v; }
    public BigDecimal getLastLng() { return lastLng; }
    public void setLastLng(BigDecimal v) { this.lastLng = v; }
    public LocalDateTime getLastSeen() { return lastSeen; }
    public void setLastSeen(LocalDateTime v) { this.lastSeen = v; }
}
