package com.foodapp.restaurant.repo;

import com.foodapp.restaurant.entity.MenuCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuCategoryRepository extends JpaRepository<MenuCategory, Long> {
    List<MenuCategory> findByRestaurantIdOrderBySortOrderAscIdAsc(Long restaurantId);
    Optional<MenuCategory> findByIdAndRestaurantId(Long id, Long restaurantId);
}
