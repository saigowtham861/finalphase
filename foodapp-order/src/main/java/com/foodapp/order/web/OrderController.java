package com.foodapp.order.web;

import com.foodapp.order.dto.OrderDtos.*;
import com.foodapp.order.service.OrderService;
import com.foodapp.order.service.ReviewService;
import com.foodapp.user.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Customer order APIs. Whole /api/v1/orders/** tree requires ROLE_CUSTOMER (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orders;
    private final ReviewService reviews;

    public OrderController(OrderService orders, ReviewService reviews) {
        this.orders = orders;
        this.reviews = reviews;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody PlaceOrderRequest req,
                               @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return orders.placeOrder(au.id(), req, idempotencyKey);
    }

    @GetMapping
    public List<OrderResponse> list(@AuthenticationPrincipal AuthUser au,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return orders.list(au.id(), page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return orders.get(au.id(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return orders.cancelByCustomer(au.id(), id);
    }

    @PostMapping("/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse review(@AuthenticationPrincipal AuthUser au, @PathVariable Long id,
                                 @Valid @RequestBody ReviewRequest req) {
        return reviews.create(au.id(), id, req);
    }
}
