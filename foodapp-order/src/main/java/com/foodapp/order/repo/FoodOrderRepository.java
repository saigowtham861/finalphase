package com.foodapp.order.repo;

import com.foodapp.order.entity.FoodOrder;
import com.foodapp.order.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FoodOrderRepository extends JpaRepository<FoodOrder, Long> {
    Page<FoodOrder> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);
    Optional<FoodOrder> findByIdAndUserId(Long id, Long userId);
    Optional<FoodOrder> findByUserIdAndIdempotencyKey(Long userId, String key);
    List<FoodOrder> findByRestaurantIdInAndStatusInOrderByIdDesc(Collection<Long> restaurantIds, Collection<OrderStatus> statuses);
    long countByUserIdAndCouponIdAndStatusNotIn(Long userId, Long couponId, Collection<OrderStatus> statuses);
    Page<FoodOrder> findByStatusOrderByIdDesc(OrderStatus status, Pageable pageable);
    Page<FoodOrder> findAllByOrderByIdDesc(Pageable pageable);
}
