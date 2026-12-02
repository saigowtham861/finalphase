package com.foodapp.order.service;

import com.foodapp.common.ApiException;
import com.foodapp.order.dto.OrderDtos.CouponRequest;
import com.foodapp.order.dto.OrderDtos.CouponResponse;
import com.foodapp.order.entity.Coupon;
import com.foodapp.order.entity.CouponType;
import com.foodapp.order.repo.CouponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CouponService {
    private final CouponRepository coupons;

    public CouponService(CouponRepository coupons) { this.coupons = coupons; }

    @Transactional
    public CouponResponse create(CouponRequest r) {
        String code = r.code().trim().toUpperCase();
        if (coupons.findByCodeIgnoreCase(code).isPresent()) throw ApiException.badRequest("Coupon code already exists");
        if (r.type() == CouponType.PERCENT && r.value().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw ApiException.badRequest("Percent discount cannot exceed 100");
        }
        Coupon c = new Coupon();
        c.setCode(code);
        c.setDescription(r.description());
        c.setType(r.type());
        c.setDiscountValue(r.value());
        c.setMinOrder(r.minOrder() == null ? BigDecimal.ZERO : r.minOrder());
        c.setMaxDiscount(r.maxDiscount());
        c.setUsageLimit(r.usageLimit());
        c.setPerUserLimit(r.perUserLimit() == null ? 1 : r.perUserLimit());
        c.setValidFrom(r.validFrom());
        c.setValidTo(r.validTo());
        return toResponse(coupons.save(c));
    }

    public List<CouponResponse> list() { return coupons.findAllByOrderByIdDesc().stream().map(this::toResponse).toList(); }

    @Transactional
    public CouponResponse setActive(Long id, boolean active) {
        Coupon c = coupons.findById(id).orElseThrow(() -> ApiException.notFound("Coupon not found"));
        c.setActive(active);
        return toResponse(coupons.save(c));
    }

    private CouponResponse toResponse(Coupon c) {
        return new CouponResponse(c.getId(), c.getCode(), c.getDescription(), c.getType(), c.getDiscountValue(),
                c.getMinOrder(), c.getMaxDiscount(), c.getUsageLimit(), c.getUsedCount(), c.getPerUserLimit(),
                c.getValidFrom(), c.getValidTo(), c.isActive());
    }
}
