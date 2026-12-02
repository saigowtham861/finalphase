package com.foodapp.restaurant.dto;

import com.foodapp.restaurant.entity.RestaurantStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

public final class RestaurantDtos {
    private RestaurantDtos() {}

    public record RestaurantRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @Size(max = 100) String cuisine,
            @NotBlank @Size(max = 255) String addressLine,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Pincode must be 6 digits") String pincode,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal lat,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal lng,
            @NotNull LocalTime openTime,
            @NotNull LocalTime closeTime,
            @DecimalMin("0.0") BigDecimal minOrderAmount,
            @Min(5) @Max(180) Integer avgPrepMinutes) {}

    public record StatusRequest(@NotNull RestaurantStatus status) {}

    public record RestaurantResponse(Long id, Long ownerId, String name, String description, String cuisine,
                                     String addressLine, String city, String pincode,
                                     BigDecimal lat, BigDecimal lng, RestaurantStatus status,
                                     LocalTime openTime, LocalTime closeTime, boolean openNow,
                                     BigDecimal avgRating, int ratingCount,
                                     BigDecimal minOrderAmount, int avgPrepMinutes) {}

    public record NearbyRestaurant(Long id, String name, String cuisine, String city,
                                   double lat, double lng, double distanceKm,
                                   double avgRating, int ratingCount, boolean openNow,
                                   BigDecimal minOrderAmount, int avgPrepMinutes) {}

    public record RestaurantDetail(RestaurantResponse restaurant, List<MenuCategoryResponse> menu) {}

    public record CategoryRequest(@NotBlank @Size(max = 100) String name, Integer sortOrder) {}

    public record ItemRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @NotNull @DecimalMin(value = "0.01", message = "Price must be greater than 0") BigDecimal price,
            Boolean veg,
            Boolean available,
            @Size(max = 500) String imageUrl,
            Integer sortOrder) {}

    public record AvailabilityRequest(@NotNull Boolean available) {}

    public record MenuItemResponse(Long id, Long categoryId, String name, String description, BigDecimal price,
                                   boolean veg, boolean available, String imageUrl, int sortOrder) {}

    public record MenuCategoryResponse(Long id, String name, int sortOrder, List<MenuItemResponse> items) {}
}
