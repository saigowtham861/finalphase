package com.foodapp.order.dto;

import com.foodapp.order.entity.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    // ---- cart ----
    public record CartSetItemRequest(@NotNull Long itemId, @Min(0) @Max(20) int quantity) {}

    public record CartLine(Long itemId, String name, BigDecimal price, int quantity, BigDecimal lineTotal,
                           boolean veg, boolean available) {}

    public record CartView(Long restaurantId, String restaurantName, List<CartLine> lines,
                           BigDecimal subtotal, int itemCount) {}

    public record Quote(CartView cart, BigDecimal subtotal, BigDecimal discount, BigDecimal tax,
                        BigDecimal deliveryFee, BigDecimal total, double distanceKm,
                        String couponCode, String couponMessage) {}

    // ---- orders ----
    public record PlaceOrderRequest(@NotNull Long addressId, String couponCode, @NotNull PaymentMethod paymentMethod) {}

    public record OrderItemResponse(Long itemId, String name, BigDecimal price, int quantity,
                                    BigDecimal lineTotal, boolean veg) {}

    public record HistoryEntry(OrderStatus from, OrderStatus to, Actor actor, String note, LocalDateTime at) {}

    public record PaymentInfo(String provider, String providerOrderId, String keyId, long amountPaise,
                              String currency, PaymentStatus status) {}

    public record OrderResponse(Long id, Long restaurantId, String restaurantName, OrderStatus status,
                                PaymentMethod paymentMethod, String deliveryAddress,
                                BigDecimal subtotal, BigDecimal tax, BigDecimal deliveryFee,
                                BigDecimal discount, BigDecimal total, String couponCode,
                                LocalDateTime createdAt, List<OrderItemResponse> items,
                                PaymentInfo payment, List<HistoryEntry> history) {}

    // ---- reviews ----
    public record ReviewRequest(@Min(1) @Max(5) int restaurantRating,
                                @Min(1) @Max(5) Integer deliveryRating,
                                @Size(max = 500) String comment) {}

    public record ReviewResponse(Long id, Long orderId, String customerName, int restaurantRating,
                                 Integer deliveryRating, String comment, LocalDateTime createdAt) {}

    // ---- coupons ----
    public record CouponRequest(@NotBlank @Size(max = 30) String code, @Size(max = 255) String description,
                                @NotNull CouponType type,
                                @NotNull @DecimalMin("0.01") BigDecimal value,
                                @DecimalMin("0.0") BigDecimal minOrder, @DecimalMin("0.0") BigDecimal maxDiscount,
                                @Min(1) Integer usageLimit, @Min(1) Integer perUserLimit,
                                LocalDateTime validFrom, LocalDateTime validTo) {}

    public record CouponResponse(Long id, String code, String description, CouponType type, BigDecimal value,
                                 BigDecimal minOrder, BigDecimal maxDiscount, Integer usageLimit, int usedCount,
                                 int perUserLimit, LocalDateTime validFrom, LocalDateTime validTo, boolean active) {}

    public record ActiveRequest(@NotNull Boolean active) {}

    // ---- notifications ----
    public record NotificationResponse(Long id, String title, String body, String type, Long orderId,
                                       boolean read, LocalDateTime createdAt) {}
}
