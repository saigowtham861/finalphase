package com.foodapp.order.event;

import com.foodapp.order.entity.OrderStatus;

/** Published inside the transaction that changes an order's status; listeners run AFTER_COMMIT. */
public record OrderStatusChangedEvent(Long orderId, Long userId, Long restaurantId, OrderStatus from, OrderStatus to) {}
