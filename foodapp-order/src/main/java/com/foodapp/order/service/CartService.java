package com.foodapp.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodapp.common.ApiException;
import com.foodapp.order.dto.OrderDtos.CartLine;
import com.foodapp.order.dto.OrderDtos.CartView;
import com.foodapp.restaurant.entity.MenuItem;
import com.foodapp.restaurant.entity.Restaurant;
import com.foodapp.restaurant.entity.RestaurantStatus;
import com.foodapp.restaurant.repo.MenuItemRepository;
import com.foodapp.restaurant.repo.RestaurantRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/** One cart per user, stored in Redis (24h TTL). Prices are always re-read from the DB. */
@Service
public class CartService {
    private static final Duration TTL = Duration.ofHours(24);
    private static final int MAX_QTY = 20;

    public record CartData(Long restaurantId, Map<Long, Integer> items) {}

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final MenuItemRepository menuItems;
    private final RestaurantRepository restaurants;

    public CartService(StringRedisTemplate redis, ObjectMapper mapper, MenuItemRepository menuItems,
                       RestaurantRepository restaurants) {
        this.redis = redis;
        this.mapper = mapper;
        this.menuItems = menuItems;
        this.restaurants = restaurants;
    }

    private String key(Long userId) { return "cart:" + userId; }

    public CartData load(Long userId) {
        String json = redis.opsForValue().get(key(userId));
        if (json == null) return null;
        try {
            return mapper.readValue(json, CartData.class);
        } catch (JsonProcessingException e) {
            redis.delete(key(userId));
            return null;
        }
    }

    private void save(Long userId, CartData data) {
        if (data == null || data.items().isEmpty()) {
            redis.delete(key(userId));
            return;
        }
        try {
            redis.opsForValue().set(key(userId), mapper.writeValueAsString(data), TTL);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public void clear(Long userId) { redis.delete(key(userId)); }

    public CartView setItem(Long userId, Long itemId, int quantity, boolean replace) {
        if (quantity < 0 || quantity > MAX_QTY) throw ApiException.badRequest("Quantity must be between 0 and " + MAX_QTY);
        MenuItem item = menuItems.findById(itemId).orElseThrow(() -> ApiException.notFound("Menu item not found"));
        CartData cart = load(userId);

        if (quantity > 0) {
            if (!item.isAvailable()) throw ApiException.badRequest("Item is currently unavailable");
            Restaurant r = restaurants.findById(item.getRestaurantId())
                    .orElseThrow(() -> ApiException.notFound("Restaurant not found"));
            if (r.getStatus() != RestaurantStatus.ACTIVE) throw ApiException.badRequest("Restaurant is not accepting orders");
            if (cart != null && !cart.items().isEmpty() && !cart.restaurantId().equals(item.getRestaurantId())) {
                if (!replace) {
                    throw new ApiException(HttpStatus.CONFLICT,
                            "Cart has items from another restaurant. Retry with replace=true to start a new cart");
                }
                cart = null;
            }
        }
        if (cart == null) {
            if (quantity == 0) return view(userId);
            cart = new CartData(item.getRestaurantId(), new LinkedHashMap<>());
        }
        Map<Long, Integer> items = new LinkedHashMap<>(cart.items());
        if (quantity == 0) items.remove(itemId); else items.put(itemId, quantity);
        save(userId, new CartData(cart.restaurantId(), items));
        return view(userId);
    }

    public CartView view(Long userId) {
        CartData cart = load(userId);
        if (cart == null || cart.items().isEmpty()) {
            return new CartView(null, null, List.of(), BigDecimal.ZERO, 0);
        }
        Map<Long, MenuItem> byId = menuItems.findAllById(cart.items().keySet()).stream()
                .collect(Collectors.toMap(MenuItem::getId, m -> m));
        List<CartLine> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int count = 0;
        for (Map.Entry<Long, Integer> e : cart.items().entrySet()) {
            MenuItem m = byId.get(e.getKey());
            if (m == null) continue;
            BigDecimal lineTotal = m.getPrice().multiply(BigDecimal.valueOf(e.getValue()));
            boolean ok = m.isAvailable();
            lines.add(new CartLine(m.getId(), m.getName(), m.getPrice(), e.getValue(), lineTotal, m.isVeg(), ok));
            if (ok) {
                subtotal = subtotal.add(lineTotal);
                count += e.getValue();
            }
        }
        String name = restaurants.findById(cart.restaurantId()).map(Restaurant::getName).orElse("");
        return new CartView(cart.restaurantId(), name, lines, subtotal, count);
    }
}
