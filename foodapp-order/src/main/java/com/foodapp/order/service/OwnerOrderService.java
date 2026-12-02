package com.foodapp.order.service;

import com.foodapp.common.ApiException;
import com.foodapp.order.dto.OrderDtos.OrderResponse;
import com.foodapp.order.entity.Actor;
import com.foodapp.order.entity.FoodOrder;
import com.foodapp.order.entity.OrderStatus;
import com.foodapp.order.repo.FoodOrderRepository;
import com.foodapp.restaurant.entity.Restaurant;
import com.foodapp.restaurant.repo.RestaurantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Order actions performed by the restaurant (accept / reject / preparing / ready / cancel). */
@Service
public class OwnerOrderService {
    private static final List<OrderStatus> ACTIVE = List.of(OrderStatus.PLACED, OrderStatus.ACCEPTED,
            OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP);

    private final FoodOrderRepository orders;
    private final RestaurantRepository restaurants;
    private final OrderService orderService;

    public OwnerOrderService(FoodOrderRepository orders, RestaurantRepository restaurants, OrderService orderService) {
        this.orders = orders;
        this.restaurants = restaurants;
        this.orderService = orderService;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(Long ownerId, List<OrderStatus> statuses) {
        List<Long> ids = restaurants.findByOwnerIdOrderByIdDesc(ownerId).stream().map(Restaurant::getId).toList();
        if (ids.isEmpty()) return List.of();
        List<OrderStatus> st = (statuses == null || statuses.isEmpty()) ? ACTIVE : statuses;
        return orders.findByRestaurantIdInAndStatusInOrderByIdDesc(ids, st).stream()
                .map(o -> orderService.toResponse(o, false)).toList();
    }

    @Transactional
    public OrderResponse act(Long ownerId, Long orderId, OrderStatus to, String note) {
        FoodOrder o = orders.findById(orderId).orElseThrow(() -> ApiException.notFound("Order not found"));
        restaurants.findByIdAndOwnerId(o.getRestaurantId(), ownerId).orElseThrow(() -> ApiException.notFound("Order not found"));
        o = orderService.transition(o, to, Actor.RESTAURANT, ownerId, note);
        return orderService.toResponse(o, true);
    }
}
