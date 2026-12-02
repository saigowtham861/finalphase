package com.foodapp.restaurant.web;

import com.foodapp.restaurant.dto.RestaurantDtos.RestaurantResponse;
import com.foodapp.restaurant.entity.RestaurantStatus;
import com.foodapp.restaurant.service.RestaurantService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin approval workflow. URL security (/api/v1/admin/** => ROLE_ADMIN) is in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/admin/restaurants")
public class AdminRestaurantController {
    private final RestaurantService service;

    public AdminRestaurantController(RestaurantService service) { this.service = service; }

    @GetMapping
    public List<RestaurantResponse> list(@RequestParam(defaultValue = "PENDING") RestaurantStatus status) {
        return service.listByStatus(status);
    }

    @PostMapping("/{id}/approve")
    public RestaurantResponse approve(@PathVariable Long id) { return service.approve(id); }

    @PostMapping("/{id}/reject")
    public RestaurantResponse reject(@PathVariable Long id) { return service.reject(id); }
}
