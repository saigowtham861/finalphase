package com.foodapp.delivery.service;

import com.foodapp.common.ApiException;
import com.foodapp.delivery.dto.DeliveryDtos.PartnerRequest;
import com.foodapp.delivery.dto.DeliveryDtos.PartnerResponse;
import com.foodapp.delivery.entity.DeliveryPartner;
import com.foodapp.delivery.entity.PartnerStatus;
import com.foodapp.delivery.repo.DeliveryPartnerRepository;
import com.foodapp.user.entity.User;
import com.foodapp.user.repo.UserRepository;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class PartnerService {
    private final DeliveryPartnerRepository partners;
    private final UserRepository users;
    private final StringRedisTemplate redis;
    private final TrackingService tracking;

    public PartnerService(DeliveryPartnerRepository partners, UserRepository users, StringRedisTemplate redis,
                          TrackingService tracking) {
        this.partners = partners;
        this.users = users;
        this.redis = redis;
        this.tracking = tracking;
    }

    public DeliveryPartner require(Long userId) {
        return partners.findByUserId(userId)
                .orElseThrow(() -> ApiException.badRequest("Create your partner profile first (POST /api/v1/partner/profile)"));
    }

    @Transactional
    public PartnerResponse register(Long userId, PartnerRequest r) {
        DeliveryPartner p = partners.findByUserId(userId).orElseGet(() -> {
            DeliveryPartner np = new DeliveryPartner();
            np.setUserId(userId);
            np.setStatus(PartnerStatus.OFFLINE);
            return np;
        });
        p.setVehicleType(r.vehicleType().trim());
        p.setVehicleNumber(r.vehicleNumber().trim().toUpperCase());
        return toResponse(partners.save(p));
    }

    public PartnerResponse me(Long userId) { return toResponse(require(userId)); }

    @Transactional
    public PartnerResponse setStatus(Long userId, PartnerStatus target) {
        DeliveryPartner p = require(userId);
        if (target == PartnerStatus.BUSY) throw ApiException.badRequest("BUSY is set automatically when you accept a delivery");
        if (p.getStatus() == PartnerStatus.BUSY) throw ApiException.badRequest("Finish your active delivery first");
        p.setStatus(target);
        if (target == PartnerStatus.OFFLINE) {
            redis.opsForGeo().remove(DeliveryKeys.GEO, String.valueOf(p.getId()));
            redis.delete(DeliveryKeys.loc(p.getId()));
        } else {
            DeliveryKeys.restoreGeo(redis, p.getId());
        }
        return toResponse(partners.save(p));
    }

    /** Called every ~5s by the partner app. Keeps Redis GEO fresh; syncs to MySQL at most once a minute. */
    public void updateLocation(Long userId, double lat, double lng) {
        DeliveryPartner p = require(userId);
        if (p.getStatus() == PartnerStatus.OFFLINE) throw ApiException.badRequest("Go online first");
        Long id = p.getId();
        redis.opsForValue().set(DeliveryKeys.loc(id), lat + "," + lng, Duration.ofSeconds(90));
        if (p.getStatus() == PartnerStatus.ONLINE) {
            redis.opsForGeo().add(DeliveryKeys.GEO, new Point(lng, lat), String.valueOf(id));
        }
        Boolean first = redis.opsForValue().setIfAbsent(DeliveryKeys.dbSync(id), "1", Duration.ofSeconds(60));
        if (Boolean.TRUE.equals(first)) {
            p.setLastLat(BigDecimal.valueOf(lat));
            p.setLastLng(BigDecimal.valueOf(lng));
            p.setLastSeen(LocalDateTime.now());
            partners.save(p);
        }
        String activeOrder = redis.opsForValue().get(DeliveryKeys.active(id));
        if (activeOrder != null) {
            tracking.publish(Long.valueOf(activeOrder), "location", Map.of("lat", lat, "lng", lng));
        }
    }

    public List<PartnerResponse> listAll() { return partners.findAll().stream().map(this::toResponse).toList(); }

    private PartnerResponse toResponse(DeliveryPartner p) {
        User u = users.findById(p.getUserId()).orElse(null);
        return new PartnerResponse(p.getId(), p.getUserId(), u == null ? null : u.getName(), u == null ? null : u.getPhone(),
                p.getVehicleType(), p.getVehicleNumber(), p.getStatus(),
                p.getLastLat() == null ? null : p.getLastLat().doubleValue(),
                p.getLastLng() == null ? null : p.getLastLng().doubleValue());
    }
}
