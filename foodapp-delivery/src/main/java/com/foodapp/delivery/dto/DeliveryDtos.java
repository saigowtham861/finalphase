package com.foodapp.delivery.dto;

import com.foodapp.delivery.entity.DeliveryStatus;
import com.foodapp.delivery.entity.PartnerStatus;
import com.foodapp.order.entity.OrderStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class DeliveryDtos {
    private DeliveryDtos() {}

    public record PartnerRequest(@NotBlank @Size(max = 20) String vehicleType,
                                 @NotBlank @Size(max = 20) String vehicleNumber) {}

    public record PartnerStatusRequest(@NotNull PartnerStatus status) {}

    public record LocationRequest(@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double lat,
                                  @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double lng) {}

    public record PartnerResponse(Long id, Long userId, String name, String phone, String vehicleType,
                                  String vehicleNumber, PartnerStatus status, Double lastLat, Double lastLng) {}

    public record OfferResponse(Long orderId, String restaurantName, String pickupAddress, double pickupLat,
                                double pickupLng, double dropLat, double dropLng, double tripKm,
                                BigDecimal payout, Long expiresInSeconds) {}

    public record DeliveryResponse(Long orderId, DeliveryStatus status, OrderStatus orderStatus,
                                   String restaurantName, String pickupAddress, double pickupLat, double pickupLng,
                                   String dropAddress, double dropLat, double dropLng,
                                   String customerName, String customerPhone,
                                   BigDecimal orderTotal, BigDecimal collectAmount, BigDecimal payout,
                                   boolean readyForPickup) {}

    public record EarningsResponse(BigDecimal today, long deliveriesToday, BigDecimal total) {}

    public record PartnerInfo(String name, String vehicleType, String vehicleNumber, Double lat, Double lng) {}

    public record TrackingView(Long orderId, OrderStatus orderStatus, DeliveryStatus deliveryStatus, PartnerInfo partner,
                               double restaurantLat, double restaurantLng, double dropLat, double dropLng,
                               Integer etaMinutes) {}

    public record AdminDeliveryRow(Long id, Long orderId, Long partnerId, DeliveryStatus status, BigDecimal payout) {}
}
