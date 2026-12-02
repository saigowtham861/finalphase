package com.foodapp.order.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
public class Coupon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 30) private String code;
    @Column(length = 255) private String description;
    @Enumerated(EnumType.STRING) @Column(name = "coupon_type", nullable = false, length = 10) private CouponType type;
    @Column(name = "discount_value", nullable = false, precision = 10, scale = 2) private BigDecimal discountValue;
    @Column(name = "min_order", nullable = false, precision = 10, scale = 2) private BigDecimal minOrder = BigDecimal.ZERO;
    @Column(name = "max_discount", precision = 10, scale = 2) private BigDecimal maxDiscount;
    @Column(name = "usage_limit") private Integer usageLimit;
    @Column(name = "used_count", nullable = false) private int usedCount;
    @Column(name = "per_user_limit", nullable = false) private int perUserLimit = 1;
    @Column(name = "valid_from") private LocalDateTime validFrom;
    @Column(name = "valid_to") private LocalDateTime validTo;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String v) { this.code = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public CouponType getType() { return type; }
    public void setType(CouponType v) { this.type = v; }
    public BigDecimal getDiscountValue() { return discountValue; }
    public void setDiscountValue(BigDecimal v) { this.discountValue = v; }
    public BigDecimal getMinOrder() { return minOrder; }
    public void setMinOrder(BigDecimal v) { this.minOrder = v; }
    public BigDecimal getMaxDiscount() { return maxDiscount; }
    public void setMaxDiscount(BigDecimal v) { this.maxDiscount = v; }
    public Integer getUsageLimit() { return usageLimit; }
    public void setUsageLimit(Integer v) { this.usageLimit = v; }
    public int getUsedCount() { return usedCount; }
    public int getPerUserLimit() { return perUserLimit; }
    public void setPerUserLimit(int v) { this.perUserLimit = v; }
    public LocalDateTime getValidFrom() { return validFrom; }
    public void setValidFrom(LocalDateTime v) { this.validFrom = v; }
    public LocalDateTime getValidTo() { return validTo; }
    public void setValidTo(LocalDateTime v) { this.validTo = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
}
