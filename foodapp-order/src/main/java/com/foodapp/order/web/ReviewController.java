package com.foodapp.order.web;

import com.foodapp.order.dto.OrderDtos.ReviewResponse;
import com.foodapp.order.service.ReviewService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Public (GET /api/v1/restaurants/** is permitted in SecurityConfig). */
@RestController
@RequestMapping("/api/v1/restaurants/{restaurantId}/reviews")
public class ReviewController {
    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) { this.reviews = reviews; }

    @GetMapping
    public List<ReviewResponse> list(@PathVariable Long restaurantId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return reviews.forRestaurant(restaurantId, page, size);
    }
}
