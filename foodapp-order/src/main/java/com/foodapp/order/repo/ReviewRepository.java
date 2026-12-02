package com.foodapp.order.repo;

import com.foodapp.order.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByOrderId(Long orderId);
    Page<Review> findByRestaurantIdOrderByIdDesc(Long restaurantId, Pageable pageable);
}
