package com.foodapp.restaurant.web;

import com.foodapp.restaurant.dto.RestaurantDtos.*;
import com.foodapp.restaurant.service.RestaurantService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Public browse APIs (no login needed). */
@RestController
@RequestMapping("/api/v1/restaurants")
public class RestaurantController {
    private final RestaurantService service;

    public RestaurantController(RestaurantService service) { this.service = service; }

    @GetMapping("/nearby")
    public List<NearbyRestaurant> nearby(@RequestParam double lat,
                                         @RequestParam double lng,
                                         @RequestParam(defaultValue = "5") double radiusKm,
                                         @RequestParam(required = false) String cuisine,
                                         @RequestParam(required = false) String q,
                                         @RequestParam(defaultValue = "distance") String sort,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return service.search(lat, lng, radiusKm, cuisine, q, sort, page, size);
    }

    @GetMapping("/{id}")
    public RestaurantDetail detail(@PathVariable Long id) { return service.detail(id); }
}
