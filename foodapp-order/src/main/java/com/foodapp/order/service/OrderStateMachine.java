package com.foodapp.order.service;

import com.foodapp.common.ApiException;
import com.foodapp.order.entity.Actor;
import com.foodapp.order.entity.OrderStatus;
import org.springframework.http.HttpStatus;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.foodapp.order.entity.Actor.*;
import static com.foodapp.order.entity.OrderStatus.*;

/** Single source of truth for allowed order transitions and who may perform them. */
public final class OrderStateMachine {
    private static final Map<OrderStatus, Map<OrderStatus, Set<Actor>>> RULES = new EnumMap<>(OrderStatus.class);

    static {
        allow(CREATED, PAYMENT_PENDING, SYSTEM);
        allow(CREATED, PLACED, SYSTEM);
        allow(CREATED, CANCELLED, CUSTOMER, SYSTEM);
        allow(PAYMENT_PENDING, PLACED, SYSTEM);
        allow(PAYMENT_PENDING, PAYMENT_FAILED, SYSTEM);
        allow(PAYMENT_PENDING, CANCELLED, CUSTOMER, SYSTEM, ADMIN);
        allow(PLACED, ACCEPTED, RESTAURANT, ADMIN);
        allow(PLACED, REJECTED, RESTAURANT, ADMIN);
        allow(PLACED, CANCELLED, CUSTOMER, ADMIN, SYSTEM);
        allow(ACCEPTED, PREPARING, RESTAURANT, ADMIN);
        allow(ACCEPTED, CANCELLED, RESTAURANT, ADMIN);
        allow(PREPARING, READY_FOR_PICKUP, RESTAURANT, ADMIN);
        allow(PREPARING, CANCELLED, RESTAURANT, ADMIN);
        allow(READY_FOR_PICKUP, PICKED_UP, PARTNER, ADMIN);
        allow(READY_FOR_PICKUP, CANCELLED, ADMIN);
        allow(PICKED_UP, DELIVERED, PARTNER, ADMIN);
    }

    private OrderStateMachine() {}

    private static void allow(OrderStatus from, OrderStatus to, Actor... actors) {
        RULES.computeIfAbsent(from, k -> new EnumMap<>(OrderStatus.class))
             .put(to, EnumSet.copyOf(Arrays.asList(actors)));
    }

    public static void check(OrderStatus from, OrderStatus to, Actor actor) {
        Map<OrderStatus, Set<Actor>> next = RULES.get(from);
        Set<Actor> actors = next == null ? null : next.get(to);
        if (actors == null) {
            throw ApiException.badRequest("Cannot move order from " + from + " to " + to);
        }
        if (!actors.contains(actor)) {
            throw new ApiException(HttpStatus.FORBIDDEN, actor + " is not allowed to move order from " + from + " to " + to);
        }
    }
}
