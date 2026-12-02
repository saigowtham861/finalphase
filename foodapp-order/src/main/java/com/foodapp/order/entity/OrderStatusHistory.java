package com.foodapp.order.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "order_status_history")
public class OrderStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_id", nullable = false) private Long orderId;
    @Enumerated(EnumType.STRING) @Column(name = "from_status", length = 30) private OrderStatus fromStatus;
    @Enumerated(EnumType.STRING) @Column(name = "to_status", nullable = false, length = 30) private OrderStatus toStatus;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Actor actor;
    @Column(name = "actor_id") private Long actorId;
    @Column(length = 255) private String note;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setOrderId(Long v) { this.orderId = v; }
    public OrderStatus getFromStatus() { return fromStatus; }
    public void setFromStatus(OrderStatus v) { this.fromStatus = v; }
    public OrderStatus getToStatus() { return toStatus; }
    public void setToStatus(OrderStatus v) { this.toStatus = v; }
    public Actor getActor() { return actor; }
    public void setActor(Actor v) { this.actor = v; }
    public void setActorId(Long v) { this.actorId = v; }
    public String getNote() { return note; }
    public void setNote(String v) { this.note = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
