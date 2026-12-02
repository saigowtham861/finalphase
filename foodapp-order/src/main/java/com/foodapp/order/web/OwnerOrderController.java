package com.foodapp.order.web;

import com.foodapp.order.dto.OrderDtos.OrderResponse;
import com.foodapp.order.entity.OrderStatus;
import com.foodapp.order.service.OwnerOrderService;
import com.foodapp.user.security.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Restaurant-side order handling. /api/v1/owner/** requires ROLE_RESTAURANT (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/owner/orders")
public class OwnerOrderController {
    private final OwnerOrderService service;

    public OwnerOrderController(OwnerOrderService service) { this.service = service; }

    /** Default: active orders (PLACED, ACCEPTED, PREPARING, READY_FOR_PICKUP). Pass ?status=DELIVERED,CANCELLED for history. */
    @GetMapping
    public List<OrderResponse> list(@AuthenticationPrincipal AuthUser au,
                                    @RequestParam(required = false) List<OrderStatus> status) {
        return service.list(au.id(), status);
    }

    @PostMapping("/{id}/accept")
    public OrderResponse accept(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return service.act(au.id(), id, OrderStatus.ACCEPTED, "Accepted by restaurant");
    }

    @PostMapping("/{id}/reject")
    public OrderResponse reject(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return service.act(au.id(), id, OrderStatus.REJECTED, "Rejected by restaurant");
    }

    @PostMapping("/{id}/preparing")
    public OrderResponse preparing(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return service.act(au.id(), id, OrderStatus.PREPARING, "Preparing");
    }

    @PostMapping("/{id}/ready")
    public OrderResponse ready(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return service.act(au.id(), id, OrderStatus.READY_FOR_PICKUP, "Ready for pickup");
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return service.act(au.id(), id, OrderStatus.CANCELLED, "Cancelled by restaurant");
    }
}
