package com.foodapp.user.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class UserDtos {
    private UserDtos() {}

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String name,
            @Email @Size(max = 150) String email) {}

    public record AddressRequest(
            @Size(max = 30) String label,
            @NotBlank @Size(max = 255) String line1,
            @Size(max = 255) String line2,
            @Size(max = 100) String city,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Pincode must be 6 digits") String pincode,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal lat,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal lng,
            boolean isDefault) {}

    public record AddressResponse(Long id, String label, String line1, String line2, String city,
                                  String pincode, BigDecimal lat, BigDecimal lng, boolean isDefault) {}
}
