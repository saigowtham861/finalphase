package com.foodapp.restaurant.service;

import com.foodapp.common.ApiException;
import com.foodapp.restaurant.dto.RestaurantDtos.*;
import com.foodapp.restaurant.entity.*;
import com.foodapp.restaurant.repo.*;
import com.foodapp.restaurant.util.OpenHours;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RestaurantService {
    private final RestaurantRepository restaurants;
    private final MenuCategoryRepository categories;
    private final MenuItemRepository items;
    private final NearbyRepository nearby;

    public RestaurantService(RestaurantRepository restaurants, MenuCategoryRepository categories,
                             MenuItemRepository items, NearbyRepository nearby) {
        this.restaurants = restaurants;
        this.categories = categories;
        this.items = items;
        this.nearby = nearby;
    }

    // ---------- owner ----------
    @Transactional
    public RestaurantResponse create(Long ownerId, RestaurantRequest r) {
        Restaurant e = new Restaurant();
        e.setOwnerId(ownerId);
        e.setStatus(RestaurantStatus.PENDING);   // admin must approve
        apply(e, r);
        return toResponse(restaurants.save(e));
    }

    @Transactional
    public RestaurantResponse update(Long ownerId, Long id, RestaurantRequest r) {
        Restaurant e = owned(ownerId, id);
        apply(e, r);
        return toResponse(restaurants.save(e));
    }

    public List<RestaurantResponse> listOwned(Long ownerId) {
        return restaurants.findByOwnerIdOrderByIdDesc(ownerId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public RestaurantResponse setStatus(Long ownerId, Long id, RestaurantStatus target) {
        Restaurant e = owned(ownerId, id);
        if (target != RestaurantStatus.ACTIVE && target != RestaurantStatus.PAUSED) {
            throw ApiException.badRequest("Owner can only set status ACTIVE or PAUSED");
        }
        if (e.getStatus() == RestaurantStatus.PENDING) throw ApiException.badRequest("Restaurant is awaiting admin approval");
        if (e.getStatus() == RestaurantStatus.CLOSED) throw ApiException.badRequest("Restaurant is closed/rejected. Contact support");
        e.setStatus(target);
        return toResponse(restaurants.save(e));
    }

    public Restaurant owned(Long ownerId, Long id) {
        return restaurants.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> ApiException.notFound("Restaurant not found"));
    }

    // ---------- admin ----------
    public List<RestaurantResponse> listByStatus(RestaurantStatus status) {
        return restaurants.findByStatusOrderByIdAsc(status).stream().map(this::toResponse).toList();
    }

    @Transactional
    public RestaurantResponse approve(Long id) { return adminSet(id, RestaurantStatus.ACTIVE); }

    @Transactional
    public RestaurantResponse reject(Long id) { return adminSet(id, RestaurantStatus.CLOSED); }

    private RestaurantResponse adminSet(Long id, RestaurantStatus s) {
        Restaurant e = restaurants.findById(id).orElseThrow(() -> ApiException.notFound("Restaurant not found"));
        e.setStatus(s);
        return toResponse(restaurants.save(e));
    }

    // ---------- public ----------
    public List<NearbyRestaurant> search(double lat, double lng, double radiusKm, String cuisine, String q,
                                         String sort, int page, int size) {
        if (lat < -90 || lat > 90 || lng < -180 || lng > 180) throw ApiException.badRequest("Invalid coordinates");
        if (radiusKm <= 0 || radiusKm > 30) throw ApiException.badRequest("radiusKm must be between 0 and 30");
        if (page < 0) throw ApiException.badRequest("page must be >= 0");
        if (size < 1 || size > 50) throw ApiException.badRequest("size must be between 1 and 50");
        boolean byRating = "rating".equalsIgnoreCase(sort);
        return nearby.search(lat, lng, radiusKm, cuisine, q, byRating, size, page * size);
    }

    public RestaurantDetail detail(Long id) {
        Restaurant e = restaurants.findById(id).orElseThrow(() -> ApiException.notFound("Restaurant not found"));
        if (e.getStatus() == RestaurantStatus.PENDING || e.getStatus() == RestaurantStatus.CLOSED) {
            throw ApiException.notFound("Restaurant not found");
        }
        return new RestaurantDetail(toResponse(e), menu(id));
    }

    public List<MenuCategoryResponse> menu(Long restaurantId) {
        Map<Long, List<MenuItemResponse>> byCat = items.findByRestaurantIdOrderBySortOrderAscIdAsc(restaurantId).stream()
                .collect(Collectors.groupingBy(MenuItem::getCategoryId, LinkedHashMap::new,
                        Collectors.mapping(MenuService::toItemResponse, Collectors.toList())));
        return categories.findByRestaurantIdOrderBySortOrderAscIdAsc(restaurantId).stream()
                .map(c -> new MenuCategoryResponse(c.getId(), c.getName(), c.getSortOrder(),
                        byCat.getOrDefault(c.getId(), List.of())))
                .toList();
    }

    // ---------- mapping ----------
    private void apply(Restaurant e, RestaurantRequest r) {
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setCuisine(r.cuisine());
        e.setAddressLine(r.addressLine().trim());
        e.setCity(r.city().trim());
        e.setPincode(r.pincode());
        e.setLat(r.lat());
        e.setLng(r.lng());
        e.setOpenTime(r.openTime());
        e.setCloseTime(r.closeTime());
        e.setMinOrderAmount(r.minOrderAmount() == null ? BigDecimal.ZERO : r.minOrderAmount());
        e.setAvgPrepMinutes(r.avgPrepMinutes() == null ? 20 : r.avgPrepMinutes());
    }

    private RestaurantResponse toResponse(Restaurant e) {
        return new RestaurantResponse(e.getId(), e.getOwnerId(), e.getName(), e.getDescription(), e.getCuisine(),
                e.getAddressLine(), e.getCity(), e.getPincode(), e.getLat(), e.getLng(), e.getStatus(),
                e.getOpenTime(), e.getCloseTime(), OpenHours.isOpenNow(e.getOpenTime(), e.getCloseTime()),
                e.getAvgRating(), e.getRatingCount(), e.getMinOrderAmount(), e.getAvgPrepMinutes());
    }
}
