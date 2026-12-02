package com.foodapp.delivery.service;

import com.foodapp.common.ApiException;
import com.foodapp.delivery.dto.DeliveryDtos.*;
import com.foodapp.delivery.entity.*;
import com.foodapp.delivery.repo.DeliveryPartnerRepository;
import com.foodapp.delivery.repo.DeliveryRepository;
import com.foodapp.order.entity.Actor;
import com.foodapp.order.entity.FoodOrder;
import com.foodapp.order.entity.OrderStatus;
import com.foodapp.order.entity.PaymentMethod;
import com.foodapp.order.entity.PaymentStatus;
import com.foodapp.order.repo.FoodOrderRepository;
import com.foodapp.order.repo.PaymentRepository;
import com.foodapp.order.service.NotificationService;
import com.foodapp.order.service.OrderService;
import com.foodapp.order.util.GeoUtil;
import com.foodapp.restaurant.entity.Restaurant;
import com.foodapp.restaurant.repo.RestaurantRepository;
import com.foodapp.user.entity.User;
import com.foodapp.user.repo.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Partner-side delivery flow: offers, accept/decline, pickup, deliver, earnings. */
@Service
public class DeliveryService {
    private static final List<DeliveryStatus> ACTIVE = List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP);

    private final DeliveryRepository deliveries;
    private final DeliveryPartnerRepository partners;
    private final PartnerService partnerService;
    private final FoodOrderRepository orders;
    private final RestaurantRepository restaurants;
    private final UserRepository users;
    private final OrderService orderService;
    private final PaymentRepository payments;
    private final StringRedisTemplate redis;
    private final NotificationService notifications;

    public DeliveryService(DeliveryRepository deliveries, DeliveryPartnerRepository partners, PartnerService partnerService,
                           FoodOrderRepository orders, RestaurantRepository restaurants, UserRepository users,
                           OrderService orderService, PaymentRepository payments, StringRedisTemplate redis,
                           NotificationService notifications) {
        this.deliveries = deliveries;
        this.partners = partners;
        this.partnerService = partnerService;
        this.orders = orders;
        this.restaurants = restaurants;
        this.users = users;
        this.orderService = orderService;
        this.payments = payments;
        this.redis = redis;
        this.notifications = notifications;
    }

    // ------------------------------------------------------------------ offers

    @Transactional(readOnly = true)
    public OfferResponse currentOffer(Long userId) {
        DeliveryPartner p = partnerService.require(userId);
        String orderId = redis.opsForValue().get(DeliveryKeys.offer(p.getId()));
        if (orderId == null) return null;
        Delivery d = deliveries.findByOrderId(Long.valueOf(orderId)).orElse(null);
        if (d == null || d.getStatus() != DeliveryStatus.SEARCHING || !p.getId().equals(d.getOfferedPartnerId())) return null;
        FoodOrder o = orders.findById(d.getOrderId()).orElse(null);
        if (o == null) return null;
        Restaurant r = restaurants.findById(o.getRestaurantId()).orElse(null);
        if (r == null) return null;
        Long ttl = redis.getExpire(DeliveryKeys.offer(p.getId()));
        double tripKm = Math.round(GeoUtil.distanceKm(d.getPickupLat().doubleValue(), d.getPickupLng().doubleValue(),
                d.getDropLat().doubleValue(), d.getDropLng().doubleValue()) * 100.0) / 100.0;
        return new OfferResponse(d.getOrderId(), r.getName(), r.getAddressLine() + ", " + r.getCity(),
                d.getPickupLat().doubleValue(), d.getPickupLng().doubleValue(),
                d.getDropLat().doubleValue(), d.getDropLng().doubleValue(), tripKm, d.getDeliveryFee(), ttl);
    }

    @Transactional
    public DeliveryResponse acceptOffer(Long userId, Long orderId) {
        DeliveryPartner p = partnerService.require(userId);
        String offered = redis.opsForValue().get(DeliveryKeys.offer(p.getId()));
        if (offered == null || !offered.equals(String.valueOf(orderId))) {
            throw ApiException.badRequest("Offer expired or not available");
        }
        Delivery d = deliveries.findByOrderId(orderId).orElseThrow(() -> ApiException.notFound("Delivery not found"));
        if (d.getStatus() != DeliveryStatus.SEARCHING || !p.getId().equals(d.getOfferedPartnerId())) {
            throw ApiException.badRequest("Offer is no longer available");
        }
        d.setPartnerId(p.getId());
        d.setStatus(DeliveryStatus.ASSIGNED);
        d.setAssignedAt(LocalDateTime.now());
        d = deliveries.save(d);

        p.setStatus(PartnerStatus.BUSY);
        partners.save(p);
        redis.delete(DeliveryKeys.offer(p.getId()));
        redis.opsForGeo().remove(DeliveryKeys.GEO, String.valueOf(p.getId()));
        redis.opsForValue().set(DeliveryKeys.active(p.getId()), String.valueOf(orderId), Duration.ofHours(6));

        FoodOrder o = orders.findById(orderId).orElseThrow(() -> ApiException.notFound("Order not found"));
        String name = users.findById(p.getUserId()).map(User::getName).orElse("Your delivery partner");
        notifications.notify(o.getUserId(), "Delivery partner assigned",
                name + " will pick up order #" + orderId, "PARTNER_ASSIGNED", orderId);
        return toResponse(d);
    }

    @Transactional
    public void declineOffer(Long userId, Long orderId) {
        DeliveryPartner p = partnerService.require(userId);
        String offered = redis.opsForValue().get(DeliveryKeys.offer(p.getId()));
        if (offered == null || !offered.equals(String.valueOf(orderId))) return;     // idempotent
        redis.delete(DeliveryKeys.offer(p.getId()));
        Delivery d = deliveries.findByOrderId(orderId).orElse(null);
        if (d != null && d.getStatus() == DeliveryStatus.SEARCHING && p.getId().equals(d.getOfferedPartnerId())) {
            d.setOfferedPartnerId(null);
            d.setOfferedAt(LocalDateTime.now().minusHours(1));      // makes it due on the next scheduler tick
            deliveries.save(d);
        }
    }

    // ------------------------------------------------------------------ active delivery

    @Transactional(readOnly = true)
    public DeliveryResponse currentDelivery(Long userId) {
        DeliveryPartner p = partnerService.require(userId);
        return deliveries.findFirstByPartnerIdAndStatusInOrderByIdDesc(p.getId(), ACTIVE).map(this::toResponse).orElse(null);
    }

    @Transactional
    public DeliveryResponse pickup(Long userId, Long orderId) {
        DeliveryPartner p = partnerService.require(userId);
        Delivery d = ownDelivery(p, orderId, DeliveryStatus.ASSIGNED, "This delivery is not assigned to you or already picked up");
        orderService.transitionById(orderId, OrderStatus.PICKED_UP, Actor.PARTNER, userId, "Picked up by partner");
        d.setStatus(DeliveryStatus.PICKED_UP);
        d.setPickedAt(LocalDateTime.now());
        return toResponse(deliveries.save(d));
    }

    @Transactional
    public DeliveryResponse deliver(Long userId, Long orderId) {
        DeliveryPartner p = partnerService.require(userId);
        Delivery d = ownDelivery(p, orderId, DeliveryStatus.PICKED_UP, "Pick up the order first");
        orderService.transitionById(orderId, OrderStatus.DELIVERED, Actor.PARTNER, userId, "Delivered by partner");
        d.setStatus(DeliveryStatus.DELIVERED);
        d.setDeliveredAt(LocalDateTime.now());
        d = deliveries.save(d);

        payments.findByOrderId(orderId).ifPresent(pay -> {          // cash collected on delivery
            if (pay.getMethod() == PaymentMethod.COD && pay.getStatus() == PaymentStatus.COD) {
                pay.setStatus(PaymentStatus.PAID);
                payments.save(pay);
            }
        });
        p.setStatus(PartnerStatus.ONLINE);
        partners.save(p);
        redis.delete(DeliveryKeys.active(p.getId()));
        DeliveryKeys.restoreGeo(redis, p.getId());
        return toResponse(d);
    }

    /** Called when an order is cancelled/rejected: stop searching and free the partner. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void cancelForOrder(Long orderId) {
        Delivery d = deliveries.findByOrderId(orderId).orElse(null);
        if (d == null || d.getStatus() == DeliveryStatus.DELIVERED || d.getStatus() == DeliveryStatus.CANCELLED) return;
        if (d.getOfferedPartnerId() != null) redis.delete(DeliveryKeys.offer(d.getOfferedPartnerId()));
        if (d.getPartnerId() != null) {
            partners.findById(d.getPartnerId()).ifPresent(p -> {
                p.setStatus(PartnerStatus.ONLINE);
                partners.save(p);
                redis.delete(DeliveryKeys.active(p.getId()));
                DeliveryKeys.restoreGeo(redis, p.getId());
                notifications.notify(p.getUserId(), "Delivery cancelled", "Order #" + orderId + " was cancelled", "DELIVERY_CANCELLED", orderId);
            });
        }
        d.setStatus(DeliveryStatus.CANCELLED);
        deliveries.save(d);
    }

    // ------------------------------------------------------------------ earnings / admin

    @Transactional(readOnly = true)
    public EarningsResponse earnings(Long userId) {
        DeliveryPartner p = partnerService.require(userId);
        LocalDateTime today = LocalDate.now().atStartOfDay();
        BigDecimal todaySum = nz(deliveries.sumPayout(p.getId(), DeliveryStatus.DELIVERED, today));
        long todayCount = deliveries.countByPartnerIdAndStatusAndDeliveredAtGreaterThanEqual(p.getId(), DeliveryStatus.DELIVERED, today);
        BigDecimal total = nz(deliveries.sumPayout(p.getId(), DeliveryStatus.DELIVERED, LocalDateTime.of(2000, 1, 1, 0, 0)));
        return new EarningsResponse(todaySum, todayCount, total);
    }

    @Transactional(readOnly = true)
    public List<AdminDeliveryRow> adminList(DeliveryStatus status, int page, int size) {
        if (page < 0 || size < 1 || size > 50) throw ApiException.badRequest("Invalid paging (size 1-50)");
        var pageable = PageRequest.of(page, size);
        var result = status == null ? deliveries.findAllByOrderByIdDesc(pageable) : deliveries.findByStatusOrderByIdDesc(status, pageable);
        return result.stream().map(d -> new AdminDeliveryRow(d.getId(), d.getOrderId(), d.getPartnerId(), d.getStatus(), d.getDeliveryFee())).toList();
    }

    // ------------------------------------------------------------------ helpers

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    private Delivery ownDelivery(DeliveryPartner p, Long orderId, DeliveryStatus expected, String message) {
        Delivery d = deliveries.findByOrderId(orderId).orElseThrow(() -> ApiException.notFound("Delivery not found"));
        if (!p.getId().equals(d.getPartnerId()) || d.getStatus() != expected) throw ApiException.badRequest(message);
        return d;
    }

    private DeliveryResponse toResponse(Delivery d) {
        FoodOrder o = orders.findById(d.getOrderId()).orElseThrow(() -> ApiException.notFound("Order not found"));
        Restaurant r = restaurants.findById(o.getRestaurantId()).orElseThrow(() -> ApiException.notFound("Restaurant not found"));
        boolean showCustomer = d.getStatus() == DeliveryStatus.ASSIGNED || d.getStatus() == DeliveryStatus.PICKED_UP;
        User c = showCustomer ? users.findById(o.getUserId()).orElse(null) : null;
        BigDecimal collect = o.getPaymentMethod() == PaymentMethod.COD ? o.getTotal() : BigDecimal.ZERO;
        return new DeliveryResponse(d.getOrderId(), d.getStatus(), o.getStatus(), r.getName(),
                r.getAddressLine() + ", " + r.getCity(), d.getPickupLat().doubleValue(), d.getPickupLng().doubleValue(),
                o.getDeliveryAddress(), d.getDropLat().doubleValue(), d.getDropLng().doubleValue(),
                c == null ? null : c.getName(), c == null ? null : c.getPhone(),
                o.getTotal(), collect, d.getDeliveryFee(), o.getStatus() == OrderStatus.READY_FOR_PICKUP);
    }
}
