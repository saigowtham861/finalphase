package com.foodapp.order.event;

import com.foodapp.order.service.NotificationService;
import com.foodapp.restaurant.repo.RestaurantRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Turns order status changes into in-app notifications (and push, once a provider is plugged in). */
@Component
public class NotificationEventListener {
    private final NotificationService notifications;
    private final RestaurantRepository restaurants;

    public NotificationEventListener(NotificationService notifications, RestaurantRepository restaurants) {
        this.notifications = notifications;
        this.restaurants = restaurants;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(OrderStatusChangedEvent e) {
        Long id = e.orderId();
        Long user = e.userId();
        switch (e.to()) {
            case PLACED -> {
                notifications.notify(user, "Order placed", "Order #" + id + " is placed. Waiting for the restaurant to accept.", "ORDER_PLACED", id);
                restaurants.findById(e.restaurantId()).ifPresent(r ->
                        notifications.notify(r.getOwnerId(), "New order", "You have a new order #" + id, "NEW_ORDER", id));
            }
            case ACCEPTED -> notifications.notify(user, "Order accepted", "The restaurant accepted order #" + id, "ORDER_ACCEPTED", id);
            case PREPARING -> notifications.notify(user, "Preparing your food", "Order #" + id + " is being prepared", "ORDER_PREPARING", id);
            case READY_FOR_PICKUP -> notifications.notify(user, "Food is ready", "Order #" + id + " is ready for pickup", "ORDER_READY", id);
            case PICKED_UP -> notifications.notify(user, "Out for delivery", "Your order #" + id + " is on the way", "ORDER_PICKED_UP", id);
            case DELIVERED -> notifications.notify(user, "Delivered", "Order #" + id + " was delivered. Rate your experience!", "ORDER_DELIVERED", id);
            case CANCELLED -> notifications.notify(user, "Order cancelled", "Order #" + id + " was cancelled. Any online payment will be refunded.", "ORDER_CANCELLED", id);
            case REJECTED -> notifications.notify(user, "Order rejected", "Sorry, the restaurant could not take order #" + id + ". Any online payment will be refunded.", "ORDER_REJECTED", id);
            case PAYMENT_FAILED -> notifications.notify(user, "Payment failed", "Payment for order #" + id + " failed", "PAYMENT_FAILED", id);
            default -> { }
        }
    }
}
