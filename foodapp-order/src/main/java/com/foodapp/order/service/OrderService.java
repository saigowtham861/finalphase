package com.foodapp.order.service;

import com.foodapp.common.ApiException;
import com.foodapp.order.dto.OrderDtos.*;
import com.foodapp.order.entity.*;
import com.foodapp.order.event.OrderStatusChangedEvent;
import com.foodapp.order.payment.PaymentGateway;
import com.foodapp.order.repo.*;
import com.foodapp.restaurant.entity.MenuItem;
import com.foodapp.restaurant.entity.Restaurant;
import com.foodapp.restaurant.entity.RestaurantStatus;
import com.foodapp.restaurant.repo.MenuItemRepository;
import com.foodapp.restaurant.repo.RestaurantRepository;
import com.foodapp.restaurant.util.OpenHours;
import com.foodapp.user.entity.Address;
import com.foodapp.user.repo.AddressRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final List<OrderStatus> NOT_COUNTED = List.of(OrderStatus.CANCELLED, OrderStatus.REJECTED, OrderStatus.PAYMENT_FAILED);

    private final FoodOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final OrderStatusHistoryRepository history;
    private final PaymentRepository payments;
    private final CouponRepository coupons;
    private final CartService cart;
    private final PricingService pricing;
    private final PaymentGateway gateway;
    private final RestaurantRepository restaurants;
    private final MenuItemRepository menuItems;
    private final AddressRepository addresses;
    private final ApplicationEventPublisher events;

    public OrderService(FoodOrderRepository orders, OrderItemRepository orderItems, OrderStatusHistoryRepository history,
                        PaymentRepository payments, CouponRepository coupons, CartService cart, PricingService pricing,
                        PaymentGateway gateway, RestaurantRepository restaurants, MenuItemRepository menuItems,
                        AddressRepository addresses, ApplicationEventPublisher events) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.history = history;
        this.payments = payments;
        this.coupons = coupons;
        this.cart = cart;
        this.pricing = pricing;
        this.gateway = gateway;
        this.restaurants = restaurants;
        this.menuItems = menuItems;
        this.addresses = addresses;
        this.events = events;
    }

    private record Prepared(Restaurant restaurant, Address address, List<OrderItem> lines, BigDecimal subtotal,
                            Coupon coupon, PricingService.Result price) {}

    // ------------------------------------------------------------------ quote & place

    @Transactional(readOnly = true)
    public Quote quote(Long userId, Long addressId, String couponCode) {
        Prepared p = prepare(userId, addressId, couponCode);
        PricingService.Result r = p.price();
        return new Quote(cart.view(userId), r.subtotal(), r.discount(), r.tax(), r.deliveryFee(), r.total(),
                r.distanceKm(), p.coupon() == null ? null : p.coupon().getCode(),
                p.coupon() == null ? null : "Coupon applied");
    }

    @Transactional
    public OrderResponse placeOrder(Long userId, PlaceOrderRequest req, String idempotencyKey) {
        String idem = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();
        if (idem != null) {
            Optional<FoodOrder> existing = orders.findByUserIdAndIdempotencyKey(userId, idem);
            if (existing.isPresent()) return toResponse(existing.get(), true);
        }
        Prepared p = prepare(userId, req.addressId(), req.couponCode());
        Restaurant r = p.restaurant();
        Address a = p.address();
        PricingService.Result price = p.price();

        if (p.coupon() != null && coupons.tryUse(p.coupon().getId()) == 0) {
            throw ApiException.badRequest("Coupon is fully redeemed");
        }

        FoodOrder o = new FoodOrder();
        o.setUserId(userId);
        o.setRestaurantId(r.getId());
        o.setAddressId(a.getId());
        o.setDeliveryAddress(addressText(a));
        o.setDeliveryLat(a.getLat());
        o.setDeliveryLng(a.getLng());
        o.setStatus(OrderStatus.CREATED);
        o.setPaymentMethod(req.paymentMethod());
        o.setSubtotal(price.subtotal());
        o.setTax(price.tax());
        o.setDeliveryFee(price.deliveryFee());
        o.setDiscount(price.discount());
        o.setTotal(price.total());
        if (p.coupon() != null) {
            o.setCouponId(p.coupon().getId());
            o.setCouponCode(p.coupon().getCode());
        }
        o.setIdempotencyKey(idem);
        o = orders.saveAndFlush(o);

        for (OrderItem oi : p.lines()) oi.setOrderId(o.getId());
        orderItems.saveAll(p.lines());
        recordHistory(o.getId(), null, OrderStatus.CREATED, Actor.CUSTOMER, userId, "Order created");

        Payment pay = new Payment();
        pay.setOrderId(o.getId());
        pay.setMethod(req.paymentMethod());
        pay.setAmount(o.getTotal());
        if (req.paymentMethod() == PaymentMethod.COD) {
            pay.setProvider("COD");
            pay.setStatus(PaymentStatus.COD);
            payments.save(pay);
            o = transition(o, OrderStatus.PLACED, Actor.SYSTEM, null, "Cash on delivery order placed");
        } else {
            PaymentGateway.GatewayOrder g = gateway.createOrder(o.getId(), o.getTotal());
            pay.setProvider(gateway.name());
            pay.setProviderOrderId(g.providerOrderId());
            pay.setStatus(PaymentStatus.CREATED);
            payments.save(pay);
            o = transition(o, OrderStatus.PAYMENT_PENDING, Actor.SYSTEM, null, "Awaiting payment");
        }
        cart.clear(userId);
        return toResponse(o, true);
    }

    /** Shared by quote() and placeOrder(): validates cart, restaurant, address, items, coupon; computes price. */
    private Prepared prepare(Long userId, Long addressId, String couponCode) {
        CartService.CartData cd = cart.load(userId);
        if (cd == null || cd.items().isEmpty()) throw ApiException.badRequest("Cart is empty");

        Restaurant r = restaurants.findById(cd.restaurantId()).orElseThrow(() -> ApiException.notFound("Restaurant not found"));
        if (r.getStatus() != RestaurantStatus.ACTIVE) throw ApiException.badRequest("Restaurant is not accepting orders");
        if (!OpenHours.isOpenNow(r.getOpenTime(), r.getCloseTime())) throw ApiException.badRequest("Restaurant is closed right now");

        Address a = addresses.findByIdAndUserId(addressId, userId).orElseThrow(() -> ApiException.notFound("Address not found"));

        Map<Long, MenuItem> menu = menuItems.findAllById(cd.items().keySet()).stream()
                .collect(Collectors.toMap(MenuItem::getId, m -> m));
        List<OrderItem> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> e : cd.items().entrySet()) {
            MenuItem m = menu.get(e.getKey());
            if (m == null || !m.getRestaurantId().equals(r.getId()) || !m.isAvailable()) {
                throw ApiException.badRequest("Item no longer available: " + (m == null ? e.getKey() : m.getName()));
            }
            OrderItem oi = new OrderItem();
            oi.setItemId(m.getId());
            oi.setName(m.getName());                // snapshot
            oi.setPrice(m.getPrice());              // snapshot
            oi.setQuantity(e.getValue());
            oi.setLineTotal(m.getPrice().multiply(BigDecimal.valueOf(e.getValue())));
            oi.setVeg(m.isVeg());
            subtotal = subtotal.add(oi.getLineTotal());
            lines.add(oi);
        }
        if (subtotal.compareTo(r.getMinOrderAmount()) < 0) {
            throw ApiException.badRequest("Minimum order amount for this restaurant is Rs." + r.getMinOrderAmount());
        }

        Coupon coupon = null;
        BigDecimal discount = BigDecimal.ZERO;
        if (couponCode != null && !couponCode.isBlank()) {
            coupon = coupons.findByCodeIgnoreCase(couponCode.trim()).orElseThrow(() -> ApiException.badRequest("Invalid coupon code"));
            long used = orders.countByUserIdAndCouponIdAndStatusNotIn(userId, coupon.getId(), NOT_COUNTED);
            pricing.validateCoupon(coupon, subtotal, used);
            discount = pricing.discountFor(coupon, subtotal);
        }
        PricingService.Result price = pricing.price(subtotal, r.getLat().doubleValue(), r.getLng().doubleValue(),
                a.getLat().doubleValue(), a.getLng().doubleValue(), discount);
        if (price.distanceKm() > pricing.maxDeliveryKm()) {
            throw ApiException.badRequest("Address is outside the delivery range (max " + pricing.maxDeliveryKm() + " km)");
        }
        return new Prepared(r, a, lines, subtotal, coupon, price);
    }

    // ------------------------------------------------------------------ transitions

    @Transactional
    public FoodOrder transition(FoodOrder o, OrderStatus to, Actor actor, Long actorId, String note) {
        OrderStatus from = o.getStatus();
        OrderStateMachine.check(from, to, actor);
        o.setStatus(to);
        o = orders.save(o);
        recordHistory(o.getId(), from, to, actor, actorId, note);
        if (to == OrderStatus.CANCELLED || to == OrderStatus.REJECTED || to == OrderStatus.PAYMENT_FAILED) {
            releaseResources(o);
        }
        events.publishEvent(new OrderStatusChangedEvent(o.getId(), o.getUserId(), o.getRestaurantId(), from, to));
        return o;
    }

    /** Entry point for other modules (delivery, owner, admin). */
    @Transactional
    public FoodOrder transitionById(Long orderId, OrderStatus to, Actor actor, Long actorId, String note) {
        FoodOrder o = orders.findById(orderId).orElseThrow(() -> ApiException.notFound("Order not found"));
        return transition(o, to, actor, actorId, note);
    }

    @Transactional
    public OrderResponse cancelByCustomer(Long userId, Long orderId) {
        FoodOrder o = orders.findByIdAndUserId(orderId, userId).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (o.getStatus() != OrderStatus.CREATED && o.getStatus() != OrderStatus.PAYMENT_PENDING
                && o.getStatus() != OrderStatus.PLACED) {
            throw ApiException.badRequest("Order can no longer be cancelled");
        }
        return toResponse(transition(o, OrderStatus.CANCELLED, Actor.CUSTOMER, userId, "Cancelled by customer"), true);
    }

    @Transactional
    public OrderResponse cancelByAdmin(Long adminId, Long orderId) {
        return toResponse(transitionById(orderId, OrderStatus.CANCELLED, Actor.ADMIN, adminId, "Cancelled by admin"), true);
    }

    private void releaseResources(FoodOrder o) {
        if (o.getCouponId() != null) coupons.release(o.getCouponId());
        payments.findByOrderId(o.getId()).ifPresent(p -> {
            if (p.getStatus() == PaymentStatus.PAID && p.getMethod() == PaymentMethod.ONLINE) {
                try {
                    gateway.refund(p.getProviderPaymentId(), p.getAmount());
                    p.setStatus(PaymentStatus.REFUNDED);
                } catch (RuntimeException e) {
                    log.error("Refund failed for order {} - needs manual action", o.getId(), e);
                }
                payments.save(p);
            } else if (p.getStatus() == PaymentStatus.CREATED) {
                p.setStatus(PaymentStatus.FAILED);
                payments.save(p);
            }
        });
    }

    private void recordHistory(Long orderId, OrderStatus from, OrderStatus to, Actor actor, Long actorId, String note) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrderId(orderId);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setActor(actor);
        h.setActorId(actorId);
        h.setNote(note);
        history.save(h);
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public OrderResponse get(Long userId, Long orderId) {
        return toResponse(orders.findByIdAndUserId(orderId, userId).orElseThrow(() -> ApiException.notFound("Order not found")), true);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(Long userId, int page, int size) {
        checkPaging(page, size);
        return orders.findByUserIdOrderByIdDesc(userId, PageRequest.of(page, size)).stream()
                .map(o -> toResponse(o, false)).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> adminList(OrderStatus status, int page, int size) {
        checkPaging(page, size);
        var pageable = PageRequest.of(page, size);
        var result = status == null ? orders.findAllByOrderByIdDesc(pageable) : orders.findByStatusOrderByIdDesc(status, pageable);
        return result.stream().map(o -> toResponse(o, false)).toList();
    }

    private void checkPaging(int page, int size) {
        if (page < 0 || size < 1 || size > 50) throw ApiException.badRequest("Invalid paging (size 1-50)");
    }

    public OrderResponse toResponse(FoodOrder o, boolean detailed) {
        List<OrderItemResponse> items = orderItems.findByOrderId(o.getId()).stream()
                .map(i -> new OrderItemResponse(i.getItemId(), i.getName(), i.getPrice(), i.getQuantity(), i.getLineTotal(), i.isVeg()))
                .toList();
        String restName = restaurants.findById(o.getRestaurantId()).map(Restaurant::getName).orElse("");
        PaymentInfo pi = null;
        List<HistoryEntry> hist = null;
        if (detailed) {
            pi = payments.findByOrderId(o.getId()).map(p -> new PaymentInfo(p.getProvider(), p.getProviderOrderId(),
                    gateway.publicKey(), o.getTotal().movePointRight(2).longValue(), "INR", p.getStatus())).orElse(null);
            hist = history.findByOrderIdOrderByIdAsc(o.getId()).stream()
                    .map(h -> new HistoryEntry(h.getFromStatus(), h.getToStatus(), h.getActor(), h.getNote(), h.getCreatedAt()))
                    .toList();
        }
        return new OrderResponse(o.getId(), o.getRestaurantId(), restName, o.getStatus(), o.getPaymentMethod(),
                o.getDeliveryAddress(), o.getSubtotal(), o.getTax(), o.getDeliveryFee(), o.getDiscount(), o.getTotal(),
                o.getCouponCode(), o.getCreatedAt(), items, pi, hist);
    }

    private String addressText(Address a) {
        StringBuilder sb = new StringBuilder(a.getLine1());
        if (a.getLine2() != null && !a.getLine2().isBlank()) sb.append(", ").append(a.getLine2());
        if (a.getCity() != null && !a.getCity().isBlank()) sb.append(", ").append(a.getCity());
        sb.append(" - ").append(a.getPincode());
        return sb.toString();
    }
}
