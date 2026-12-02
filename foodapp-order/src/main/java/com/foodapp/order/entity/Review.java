package com.foodapp.order.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reviews")
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_id", nullable = false) private Long orderId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "restaurant_id", nullable = false) private Long restaurantId;
    @Column(name = "restaurant_rating", nullable = false) private int restaurantRating;
    @Column(name = "delivery_rating") private Integer deliveryRating;
    @Column(length = 500) private String comment;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long v) { this.orderId = v; }
    public Long getUserId() { return userId; }
    public void setUserId(Long v) { this.userId = v; }
    public Long getRestaurantId() { return restaurantId; }
    public void setRestaurantId(Long v) { this.restaurantId = v; }
    public int getRestaurantRating() { return restaurantRating; }
    public void setRestaurantRating(int v) { this.restaurantRating = v; }
    public Integer getDeliveryRating() { return deliveryRating; }
    public void setDeliveryRating(Integer v) { this.deliveryRating = v; }
    public String getComment() { return comment; }
    public void setComment(String v) { this.comment = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
