package com.foodapp.restaurant.repo;

import com.foodapp.restaurant.entity.Restaurant;
import com.foodapp.restaurant.entity.RestaurantStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    List<Restaurant> findByOwnerIdOrderByIdDesc(Long ownerId);
    Optional<Restaurant> findByIdAndOwnerId(Long id, Long ownerId);
    List<Restaurant> findByStatusOrderByIdAsc(RestaurantStatus status);
}
