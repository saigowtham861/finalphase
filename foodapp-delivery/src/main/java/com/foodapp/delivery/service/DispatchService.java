package com.foodapp.delivery.service;

import com.foodapp.delivery.entity.Delivery;
import com.foodapp.delivery.entity.DeliveryStatus;
import com.foodapp.delivery.entity.DeliveryPartner;
import com.foodapp.delivery.entity.PartnerStatus;
import com.foodapp.delivery.repo.DeliveryPartnerRepository;
import com.foodapp.delivery.repo.DeliveryRepository;
import com.foodapp.order.entity.FoodOrder;
import com.foodapp.order.repo.FoodOrderRepository;
import com.foodapp.order.service.NotificationService;
import com.foodapp.restaurant.entity.Restaurant;
import com.foodapp.restaurant.repo.RestaurantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Arrays;

/**
 * Finds the nearest ONLINE partner (Redis GEO), offers the delivery to ONE partner at a time,
 * and moves on to the next partner when the offer is declined or times out.
 */
@Service
public class DispatchService {
    private static final Logger log = LoggerFactory.getLogger(DispatchService.class);

    private final DeliveryRepository deliveries;
    private final DeliveryPartnerRepository partners;
    private final FoodOrderRepository orders;
    private final RestaurantRepository restaurants;
    private final StringRedisTemplate redis;
    private final NotificationService notifications;
    private final long offerTtlSeconds;
    private final double radiusKm;
    private final BigDecimal minPayout;

    public DispatchService(DeliveryRepository deliveries, DeliveryPartnerRepository partners, FoodOrderRepository orders,
                           RestaurantRepository restaurants, StringRedisTemplate redis, NotificationService notifications,
                           @Value("${app.dispatch.offer-ttl-seconds:30}") long offerTtlSeconds,
                           @Value("${app.dispatch.search-radius-km:5}") double radiusKm,
                           @Value("${app.dispatch.min-payout:25}") BigDecimal minPayout) {
        this.deliveries = deliveries;
        this.partners = partners;
        this.orders = orders;
        this.restaurants = restaurants;
        this.redis = redis;
        this.notifications = notifications;
        this.offerTtlSeconds = offerTtlSeconds;
        this.radiusKm = radiusKm;
        this.minPayout = minPayout;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void startDispatch(Long orderId) {
        if (deliveries.findByOrderId(orderId).isPresent()) return;
        FoodOrder o = orders.findById(orderId).orElse(null);
        if (o == null) return;
        Restaurant r = restaurants.findById(o.getRestaurantId()).orElse(null);
        if (r == null) return;

        Delivery d = new Delivery();
        d.setOrderId(orderId);
        d.setStatus(DeliveryStatus.SEARCHING);
        d.setPickupLat(r.getLat());
        d.setPickupLng(r.getLng());
        d.setDropLat(o.getDeliveryLat());
        d.setDropLng(o.getDeliveryLng());
        d.setDeliveryFee(o.getDeliveryFee().max(minPayout));   // partner payout
        d.setTriedPartners("");
        d = deliveries.save(d);
        offer(d);
    }

    @Transactional
    public void offerToNext(Long deliveryId) {
        Delivery d = deliveries.findById(deliveryId).orElse(null);
        if (d == null || d.getStatus() != DeliveryStatus.SEARCHING) return;
        offer(d);
    }

    /** True when a SEARCHING delivery needs a (new) offer: no current offer, or the current one timed out. */
    public boolean isDue(Delivery d) {
        LocalDateTime now = LocalDateTime.now();
        if (d.getOfferedAt() == null) return true;
        if (d.getOfferedPartnerId() == null) return d.getOfferedAt().isBefore(now.minusSeconds(10));
        return d.getOfferedAt().isBefore(now.minusSeconds(offerTtlSeconds));
    }

    private void offer(Delivery d) {
        Set<Long> tried = parse(d.getTriedPartners());
        if (d.getOfferedPartnerId() != null) redis.delete(DeliveryKeys.offer(d.getOfferedPartnerId()));

        Circle circle = new Circle(new Point(d.getPickupLng().doubleValue(), d.getPickupLat().doubleValue()),
                new Distance(radiusKm, Metrics.KILOMETERS));
        GeoResults<RedisGeoCommands.GeoLocation<String>> found = redis.opsForGeo().radius(DeliveryKeys.GEO, circle,
                RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs().includeDistance().sortAscending().limit(20));

        Long chosen = null;
        if (found != null) {
            for (GeoResult<RedisGeoCommands.GeoLocation<String>> g : found.getContent()) {
                String name = g.getContent().getName();
                Long pid = Long.valueOf(name);
                if (tried.contains(pid)) continue;
                if (!Boolean.TRUE.equals(redis.hasKey(DeliveryKeys.loc(pid)))) {      // stale heartbeat -> drop from index
                    redis.opsForGeo().remove(DeliveryKeys.GEO, name);
                    continue;
                }
                if (Boolean.TRUE.equals(redis.hasKey(DeliveryKeys.offer(pid)))) continue;   // already has an open offer
                DeliveryPartner p = partners.findById(pid).orElse(null);
                if (p == null || p.getStatus() != PartnerStatus.ONLINE) continue;
                chosen = pid;
                break;
            }
        }
        d.setOfferedAt(LocalDateTime.now());
        if (chosen == null) {
            d.setOfferedPartnerId(null);
            if (!tried.isEmpty()) d.setTriedPartners("");     // everyone was tried: start over on the next cycle
            deliveries.save(d);
            log.info("Dispatch: no partner available for order {}", d.getOrderId());
            return;
        }
        tried.add(chosen);
        d.setTriedPartners(tried.stream().map(String::valueOf).collect(Collectors.joining(",")));
        d.setOfferedPartnerId(chosen);
        deliveries.save(d);
        redis.opsForValue().set(DeliveryKeys.offer(chosen), String.valueOf(d.getOrderId()), Duration.ofSeconds(offerTtlSeconds));
        partners.findById(chosen).ifPresent(p -> notifications.notify(p.getUserId(), "New delivery request",
                "Order #" + d.getOrderId() + " is ready to be assigned. Open the app to accept.", "DELIVERY_OFFER", d.getOrderId()));
        log.info("Dispatch: offered order {} to partner {}", d.getOrderId(), chosen);
    }

    private Set<Long> parse(String csv) {
        if (csv == null || csv.isBlank()) return new LinkedHashSet<>();
        return Arrays.stream(csv.split(",")).filter(s -> !s.isBlank()).map(Long::valueOf)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
