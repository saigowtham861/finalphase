package com.foodapp.order.web;

import com.foodapp.order.dto.OrderDtos.*;
import com.foodapp.order.entity.OrderStatus;
import com.foodapp.order.service.AdminStatsService;
import com.foodapp.order.service.CouponService;
import com.foodapp.order.service.OrderService;
import com.foodapp.user.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Admin: orders, stats, coupons. /api/v1/admin/** requires ROLE_ADMIN (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminOrderController {
    private final OrderService orders;
    private final CouponService coupons;
    private final AdminStatsService stats;

    public AdminOrderController(OrderService orders, CouponService coupons, AdminStatsService stats) {
        this.orders = orders;
        this.coupons = coupons;
        this.stats = stats;
    }

    @GetMapping("/orders")
    public List<OrderResponse> orders(@RequestParam(required = false) OrderStatus status,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return orders.adminList(status, page, size);
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        return orders.cancelByAdmin(au.id(), id);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() { return stats.stats(); }

    @PostMapping("/coupons")
    @ResponseStatus(HttpStatus.CREATED)
    public CouponResponse createCoupon(@Valid @RequestBody CouponRequest req) { return coupons.create(req); }

    @GetMapping("/coupons")
    public List<CouponResponse> coupons() { return coupons.list(); }

    @PatchMapping("/coupons/{id}/active")
    public CouponResponse setActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest req) {
        return coupons.setActive(id, req.active());
    }
}
