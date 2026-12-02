package com.foodapp.order.service;

import com.foodapp.common.ApiException;
import com.foodapp.order.dto.OrderDtos.ReviewRequest;
import com.foodapp.order.dto.OrderDtos.ReviewResponse;
import com.foodapp.order.entity.FoodOrder;
import com.foodapp.order.entity.OrderStatus;
import com.foodapp.order.entity.Review;
import com.foodapp.order.repo.FoodOrderRepository;
import com.foodapp.order.repo.ReviewRepository;
import com.foodapp.user.entity.User;
import com.foodapp.user.repo.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReviewService {
    private final ReviewRepository reviews;
    private final FoodOrderRepository orders;
    private final UserRepository users;
    private final JdbcTemplate jdbc;

    public ReviewService(ReviewRepository reviews, FoodOrderRepository orders, UserRepository users, JdbcTemplate jdbc) {
        this.reviews = reviews;
        this.orders = orders;
        this.users = users;
        this.jdbc = jdbc;
    }

    @Transactional
    public ReviewResponse create(Long userId, Long orderId, ReviewRequest req) {
        FoodOrder o = orders.findByIdAndUserId(orderId, userId).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (o.getStatus() != OrderStatus.DELIVERED) throw ApiException.badRequest("You can review only delivered orders");
        if (reviews.existsByOrderId(orderId)) throw ApiException.badRequest("This order is already reviewed");

        Review r = new Review();
        r.setOrderId(orderId);
        r.setUserId(userId);
        r.setRestaurantId(o.getRestaurantId());
        r.setRestaurantRating(req.restaurantRating());
        r.setDeliveryRating(req.deliveryRating());
        r.setComment(req.comment());
        r = reviews.save(r);

        // running average, updated atomically in SQL
        jdbc.update("UPDATE restaurants SET avg_rating = ROUND((avg_rating * rating_count + ?) / (rating_count + 1), 1), "
                + "rating_count = rating_count + 1 WHERE id = ?", req.restaurantRating(), o.getRestaurantId());

        String name = users.findById(userId).map(User::getName).orElse("Customer");
        return toResponse(r, name);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> forRestaurant(Long restaurantId, int page, int size) {
        if (page < 0 || size < 1 || size > 50) throw ApiException.badRequest("Invalid paging (size 1-50)");
        List<Review> list = reviews.findByRestaurantIdOrderByIdDesc(restaurantId, PageRequest.of(page, size)).getContent();
        Set<Long> ids = new HashSet<>();
        list.forEach(r -> ids.add(r.getUserId()));
        Map<Long, String> names = users.findAllById(ids).stream().collect(Collectors.toMap(User::getId, User::getName));
        return list.stream().map(r -> toResponse(r, names.getOrDefault(r.getUserId(), "Customer"))).toList();
    }

    private ReviewResponse toResponse(Review r, String name) {
        return new ReviewResponse(r.getId(), r.getOrderId(), name, r.getRestaurantRating(), r.getDeliveryRating(),
                r.getComment(), r.getCreatedAt());
    }
}
