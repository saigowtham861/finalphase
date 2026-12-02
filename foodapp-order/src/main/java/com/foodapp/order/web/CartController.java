package com.foodapp.order.web;

import com.foodapp.order.dto.OrderDtos.*;
import com.foodapp.order.service.CartService;
import com.foodapp.order.service.OrderService;
import com.foodapp.user.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final CartService cart;
    private final OrderService orders;

    public CartController(CartService cart, OrderService orders) {
        this.cart = cart;
        this.orders = orders;
    }

    @GetMapping
    public CartView get(@AuthenticationPrincipal AuthUser au) { return cart.view(au.id()); }

    /** Sets the quantity of an item (0 removes it). Use replace=true to discard a cart from another restaurant. */
    @PutMapping("/items")
    public CartView setItem(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody CartSetItemRequest req,
                            @RequestParam(defaultValue = "false") boolean replace) {
        return cart.setItem(au.id(), req.itemId(), req.quantity(), replace);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@AuthenticationPrincipal AuthUser au) { cart.clear(au.id()); }

    @GetMapping("/quote")
    public Quote quote(@AuthenticationPrincipal AuthUser au, @RequestParam Long addressId,
                       @RequestParam(required = false) String couponCode) {
        return orders.quote(au.id(), addressId, couponCode);
    }
}
