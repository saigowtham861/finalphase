package com.foodapp.restaurant.service;

import com.foodapp.common.ApiException;
import com.foodapp.restaurant.dto.RestaurantDtos.*;
import com.foodapp.restaurant.entity.MenuCategory;
import com.foodapp.restaurant.entity.MenuItem;
import com.foodapp.restaurant.repo.MenuCategoryRepository;
import com.foodapp.restaurant.repo.MenuItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Menu management for restaurant owners. Every method verifies the restaurant belongs to the caller. */
@Service
public class MenuService {
    private final RestaurantService restaurantService;
    private final MenuCategoryRepository categories;
    private final MenuItemRepository items;

    public MenuService(RestaurantService restaurantService, MenuCategoryRepository categories, MenuItemRepository items) {
        this.restaurantService = restaurantService;
        this.categories = categories;
        this.items = items;
    }

    public List<MenuCategoryResponse> menu(Long ownerId, Long restaurantId) {
        restaurantService.owned(ownerId, restaurantId);
        return restaurantService.menu(restaurantId);
    }

    // ----- categories -----
    @Transactional
    public MenuCategoryResponse createCategory(Long ownerId, Long restaurantId, CategoryRequest r) {
        restaurantService.owned(ownerId, restaurantId);
        MenuCategory c = new MenuCategory();
        c.setRestaurantId(restaurantId);
        c.setName(r.name().trim());
        c.setSortOrder(r.sortOrder() == null ? 0 : r.sortOrder());
        c = categories.save(c);
        return new MenuCategoryResponse(c.getId(), c.getName(), c.getSortOrder(), List.of());
    }

    @Transactional
    public MenuCategoryResponse updateCategory(Long ownerId, Long restaurantId, Long id, CategoryRequest r) {
        restaurantService.owned(ownerId, restaurantId);
        MenuCategory c = category(restaurantId, id);
        c.setName(r.name().trim());
        if (r.sortOrder() != null) c.setSortOrder(r.sortOrder());
        c = categories.save(c);
        return new MenuCategoryResponse(c.getId(), c.getName(), c.getSortOrder(), List.of());
    }

    @Transactional
    public void deleteCategory(Long ownerId, Long restaurantId, Long id) {
        restaurantService.owned(ownerId, restaurantId);
        MenuCategory c = category(restaurantId, id);
        if (items.countByCategoryId(id) > 0) throw ApiException.badRequest("Category has items. Move or delete them first");
        categories.delete(c);
    }

    // ----- items -----
    @Transactional
    public MenuItemResponse createItem(Long ownerId, Long restaurantId, ItemRequest r) {
        restaurantService.owned(ownerId, restaurantId);
        category(restaurantId, r.categoryId());
        MenuItem m = new MenuItem();
        m.setRestaurantId(restaurantId);
        apply(m, r);
        return toItemResponse(items.save(m));
    }

    @Transactional
    public MenuItemResponse updateItem(Long ownerId, Long restaurantId, Long id, ItemRequest r) {
        restaurantService.owned(ownerId, restaurantId);
        category(restaurantId, r.categoryId());
        MenuItem m = item(restaurantId, id);
        apply(m, r);
        return toItemResponse(items.save(m));
    }

    @Transactional
    public MenuItemResponse setAvailability(Long ownerId, Long restaurantId, Long id, boolean available) {
        restaurantService.owned(ownerId, restaurantId);
        MenuItem m = item(restaurantId, id);
        m.setAvailable(available);
        return toItemResponse(items.save(m));
    }

    @Transactional
    public void deleteItem(Long ownerId, Long restaurantId, Long id) {
        restaurantService.owned(ownerId, restaurantId);
        items.delete(item(restaurantId, id));
    }

    // ----- helpers -----
    private MenuCategory category(Long restaurantId, Long id) {
        return categories.findByIdAndRestaurantId(id, restaurantId)
                .orElseThrow(() -> ApiException.notFound("Category not found in this restaurant"));
    }

    private MenuItem item(Long restaurantId, Long id) {
        return items.findByIdAndRestaurantId(id, restaurantId)
                .orElseThrow(() -> ApiException.notFound("Menu item not found"));
    }

    private void apply(MenuItem m, ItemRequest r) {
        m.setCategoryId(r.categoryId());
        m.setName(r.name().trim());
        m.setDescription(r.description());
        m.setPrice(r.price());
        m.setVeg(r.veg() == null || r.veg());
        m.setAvailable(r.available() == null || r.available());
        m.setImageUrl(r.imageUrl());
        m.setSortOrder(r.sortOrder() == null ? 0 : r.sortOrder());
    }

    public static MenuItemResponse toItemResponse(MenuItem m) {
        return new MenuItemResponse(m.getId(), m.getCategoryId(), m.getName(), m.getDescription(), m.getPrice(),
                m.isVeg(), m.isAvailable(), m.getImageUrl(), m.getSortOrder());
    }
}
