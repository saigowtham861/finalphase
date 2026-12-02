package com.foodapp.restaurant.web;

import com.foodapp.restaurant.dto.RestaurantDtos.*;
import com.foodapp.restaurant.service.MenuService;
import com.foodapp.restaurant.service.RestaurantService;
import com.foodapp.user.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Restaurant-owner APIs. URL security (/api/v1/owner/** => ROLE_RESTAURANT) is in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/owner/restaurants")
public class OwnerRestaurantController {
    private final RestaurantService restaurants;
    private final MenuService menu;

    public OwnerRestaurantController(RestaurantService restaurants, MenuService menu) {
        this.restaurants = restaurants;
        this.menu = menu;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RestaurantResponse create(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody RestaurantRequest r) {
        return restaurants.create(au.id(), r);
    }

    @GetMapping
    public List<RestaurantResponse> mine(@AuthenticationPrincipal AuthUser au) { return restaurants.listOwned(au.id()); }

    @PutMapping("/{id}")
    public RestaurantResponse update(@AuthenticationPrincipal AuthUser au, @PathVariable Long id,
                                     @Valid @RequestBody RestaurantRequest r) {
        return restaurants.update(au.id(), id, r);
    }

    @PatchMapping("/{id}/status")
    public RestaurantResponse status(@AuthenticationPrincipal AuthUser au, @PathVariable Long id,
                                     @Valid @RequestBody StatusRequest r) {
        return restaurants.setStatus(au.id(), id, r.status());
    }

    // ----- menu -----
    @GetMapping("/{rid}/menu")
    public List<MenuCategoryResponse> menu(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid) {
        return menu.menu(au.id(), rid);
    }

    @PostMapping("/{rid}/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public MenuCategoryResponse addCategory(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid,
                                            @Valid @RequestBody CategoryRequest r) {
        return menu.createCategory(au.id(), rid, r);
    }

    @PutMapping("/{rid}/categories/{id}")
    public MenuCategoryResponse updateCategory(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid,
                                               @PathVariable Long id, @Valid @RequestBody CategoryRequest r) {
        return menu.updateCategory(au.id(), rid, id, r);
    }

    @DeleteMapping("/{rid}/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid, @PathVariable Long id) {
        menu.deleteCategory(au.id(), rid, id);
    }

    @PostMapping("/{rid}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public MenuItemResponse addItem(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid,
                                    @Valid @RequestBody ItemRequest r) {
        return menu.createItem(au.id(), rid, r);
    }

    @PutMapping("/{rid}/items/{id}")
    public MenuItemResponse updateItem(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid,
                                       @PathVariable Long id, @Valid @RequestBody ItemRequest r) {
        return menu.updateItem(au.id(), rid, id, r);
    }

    @PatchMapping("/{rid}/items/{id}/availability")
    public MenuItemResponse availability(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid,
                                         @PathVariable Long id, @Valid @RequestBody AvailabilityRequest r) {
        return menu.setAvailability(au.id(), rid, id, r.available());
    }

    @DeleteMapping("/{rid}/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@AuthenticationPrincipal AuthUser au, @PathVariable Long rid, @PathVariable Long id) {
        menu.deleteItem(au.id(), rid, id);
    }
}
