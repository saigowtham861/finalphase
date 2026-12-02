package com.foodapp.delivery.service;

import com.foodapp.common.ApiException;
import com.foodapp.delivery.dto.DeliveryDtos.PartnerInfo;
import com.foodapp.delivery.dto.DeliveryDtos.TrackingView;
import com.foodapp.delivery.entity.Delivery;
import com.foodapp.delivery.entity.DeliveryPartner;
import com.foodapp.delivery.entity.DeliveryStatus;
import com.foodapp.delivery.repo.DeliveryPartnerRepository;
import com.foodapp.delivery.repo.DeliveryRepository;
import com.foodapp.order.entity.FoodOrder;
import com.foodapp.order.event.OrderStatusChangedEvent;
import com.foodapp.order.repo.FoodOrderRepository;
import com.foodapp.restaurant.entity.Restaurant;
import com.foodapp.restaurant.repo.RestaurantRepository;
import com.foodapp.order.util.GeoUtil;
import com.foodapp.user.entity.User;
import com.foodapp.user.repo.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class TrackingService {
    private static final Logger log = LoggerFactory.getLogger(TrackingService.class);
    private static final double AVG_SPEED_KMPH = 25.0;

    private final FoodOrderRepository orders;
    private final DeliveryRepository deliveries;
    private final DeliveryPartnerRepository partners;
    private final UserRepository users;
    private final RestaurantRepository restaurants;
    private final StringRedisTemplate redis;
    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public TrackingService(FoodOrderRepository orders, DeliveryRepository deliveries, DeliveryPartnerRepository partners,
                           UserRepository users, RestaurantRepository restaurants, StringRedisTemplate redis) {
        this.orders = orders;
        this.deliveries = deliveries;
        this.partners = partners;
        this.users = users;
        this.restaurants = restaurants;
        this.redis = redis;
    }

    @Transactional(readOnly = true)
    public TrackingView track(Long userId, Long orderId) {
        FoodOrder o = orders.findByIdAndUserId(orderId, userId).orElseThrow(() -> ApiException.notFound("Order not found"));
        Restaurant r = restaurants.findById(o.getRestaurantId()).orElseThrow(() -> ApiException.notFound("Restaurant not found"));
        Delivery d = deliveries.findByOrderId(orderId).orElse(null);

        PartnerInfo partner = null;
        Integer eta = null;
        if (d != null && d.getPartnerId() != null && (d.getStatus() == DeliveryStatus.ASSIGNED || d.getStatus() == DeliveryStatus.PICKED_UP)) {
            DeliveryPartner p = partners.findById(d.getPartnerId()).orElse(null);
            if (p != null) {
                String name = users.findById(p.getUserId()).map(User::getName).orElse("Delivery partner");
                double[] loc = DeliveryKeys.readLocation(redis, p.getId());
                partner = new PartnerInfo(name, p.getVehicleType(), p.getVehicleNumber(),
                        loc == null ? null : loc[0], loc == null ? null : loc[1]);
                if (loc != null) {
                    double km = GeoUtil.distanceKm(loc[0], loc[1], o.getDeliveryLat().doubleValue(), o.getDeliveryLng().doubleValue());
                    if (d.getStatus() == DeliveryStatus.ASSIGNED) {
                        km += GeoUtil.distanceKm(loc[0], loc[1], r.getLat().doubleValue(), r.getLng().doubleValue());
                    }
                    eta = Math.max(1, (int) Math.ceil(km / AVG_SPEED_KMPH * 60));
                }
            }
        }
        return new TrackingView(orderId, o.getStatus(), d == null ? null : d.getStatus(), partner,
                r.getLat().doubleValue(), r.getLng().doubleValue(),
                o.getDeliveryLat().doubleValue(), o.getDeliveryLng().doubleValue(), eta);
    }

    /** Server-Sent Events stream: events "snapshot", "location" and "status". */
    public SseEmitter stream(Long userId, Long orderId) {
        TrackingView snapshot = track(userId, orderId);
        SseEmitter emitter = new SseEmitter(30L * 60 * 1000);
        emitters.computeIfAbsent(orderId, k -> new CopyOnWriteArrayList<>()).add(emitter);
        Runnable cleanup = () -> remove(orderId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());
        try {
            emitter.send(SseEmitter.event().name("snapshot").data(snapshot));
        } catch (Exception e) {
            cleanup.run();
        }
        return emitter;
    }

    public void publish(Long orderId, String event, Object data) {
        List<SseEmitter> list = emitters.get(orderId);
        if (list == null) return;
        for (SseEmitter em : list) {
            try {
                em.send(SseEmitter.event().name(event).data(data));
            } catch (Exception e) {
                remove(orderId, em);
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(OrderStatusChangedEvent e) {
        publish(e.orderId(), "status", Map.of("status", e.to().name()));
    }

    private void remove(Long orderId, SseEmitter em) {
        List<SseEmitter> list = emitters.get(orderId);
        if (list != null) {
            list.remove(em);
            if (list.isEmpty()) emitters.remove(orderId);
        }
    }
}
