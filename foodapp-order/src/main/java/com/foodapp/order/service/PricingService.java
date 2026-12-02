package com.foodapp.order.service;

import com.foodapp.common.ApiException;
import com.foodapp.order.entity.Coupon;
import com.foodapp.order.entity.CouponType;
import com.foodapp.order.util.GeoUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
public class PricingService {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal taxPercent;
    private final BigDecimal baseFee;
    private final BigDecimal perKmFee;
    private final BigDecimal freeAbove;
    private final double freeKm;
    private final double maxKm;

    public PricingService(@Value("${app.pricing.tax-percent:5}") BigDecimal taxPercent,
                          @Value("${app.pricing.base-delivery-fee:20}") BigDecimal baseFee,
                          @Value("${app.pricing.per-km-fee:8}") BigDecimal perKmFee,
                          @Value("${app.pricing.free-delivery-above:499}") BigDecimal freeAbove,
                          @Value("${app.pricing.free-delivery-km:2}") double freeKm,
                          @Value("${app.pricing.max-delivery-km:10}") double maxKm) {
        this.taxPercent = taxPercent;
        this.baseFee = baseFee;
        this.perKmFee = perKmFee;
        this.freeAbove = freeAbove;
        this.freeKm = freeKm;
        this.maxKm = maxKm;
    }

    public record Result(BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal deliveryFee,
                         BigDecimal total, double distanceKm) {}

    public double maxDeliveryKm() { return maxKm; }

    public Result price(BigDecimal subtotal, double restLat, double restLng, double dropLat, double dropLng,
                        BigDecimal discount) {
        BigDecimal taxable = subtotal.subtract(discount).max(BigDecimal.ZERO);
        BigDecimal tax = taxable.multiply(taxPercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        double dist = GeoUtil.distanceKm(restLat, restLng, dropLat, dropLng);
        BigDecimal fee;
        if (subtotal.compareTo(freeAbove) >= 0) {
            fee = BigDecimal.ZERO.setScale(2);
        } else {
            double extra = Math.max(0, dist - freeKm);
            fee = baseFee.add(perKmFee.multiply(BigDecimal.valueOf(extra))).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal total = taxable.add(tax).add(fee).setScale(2, RoundingMode.HALF_UP);
        double roundedDist = Math.round(dist * 100.0) / 100.0;
        return new Result(subtotal.setScale(2, RoundingMode.HALF_UP), discount.setScale(2, RoundingMode.HALF_UP),
                tax, fee, total, roundedDist);
    }

    public void validateCoupon(Coupon c, BigDecimal subtotal, long usedByUser) {
        LocalDateTime now = LocalDateTime.now();
        if (!c.isActive()) throw ApiException.badRequest("Coupon is not active");
        if (c.getValidFrom() != null && now.isBefore(c.getValidFrom())) throw ApiException.badRequest("Coupon is not valid yet");
        if (c.getValidTo() != null && now.isAfter(c.getValidTo())) throw ApiException.badRequest("Coupon has expired");
        if (subtotal.compareTo(c.getMinOrder()) < 0) {
            throw ApiException.badRequest("Coupon needs a minimum order of Rs." + c.getMinOrder());
        }
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit()) {
            throw ApiException.badRequest("Coupon is fully redeemed");
        }
        if (usedByUser >= c.getPerUserLimit()) throw ApiException.badRequest("You have already used this coupon");
    }

    public BigDecimal discountFor(Coupon c, BigDecimal subtotal) {
        BigDecimal d;
        if (c.getType() == CouponType.PERCENT) {
            d = subtotal.multiply(c.getDiscountValue()).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            if (c.getMaxDiscount() != null) d = d.min(c.getMaxDiscount());
        } else {
            d = c.getDiscountValue();
        }
        return d.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }
}
