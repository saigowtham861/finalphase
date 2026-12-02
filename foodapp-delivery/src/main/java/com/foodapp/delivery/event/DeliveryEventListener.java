package com.foodapp.delivery.event;

import com.foodapp.delivery.service.DeliveryService;
import com.foodapp.delivery.service.DispatchService;
import com.foodapp.order.entity.OrderStatus;
import com.foodapp.order.event.OrderStatusChangedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Reacts to order lifecycle events: start dispatch when the restaurant accepts, stop it on cancel/reject. */
@Component
public class DeliveryEventListener {
    private final DispatchService dispatch;
    private final DeliveryService deliveryService;

    public DeliveryEventListener(DispatchService dispatch, DeliveryService deliveryService) {
        this.dispatch = dispatch;
        this.deliveryService = deliveryService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(OrderStatusChangedEvent e) {
        if (e.to() == OrderStatus.ACCEPTED) {
            dispatch.startDispatch(e.orderId());
        } else if (e.to() == OrderStatus.CANCELLED || e.to() == OrderStatus.REJECTED) {
            deliveryService.cancelForOrder(e.orderId());
        }
    }
}
