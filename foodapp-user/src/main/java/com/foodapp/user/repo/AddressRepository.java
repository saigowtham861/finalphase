package com.foodapp.user.repo;

import com.foodapp.user.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    @Query("select a from Address a where a.userId = :userId order by a.isDefault desc, a.id desc")
    List<Address> findAllForUser(@Param("userId") Long userId);

    Optional<Address> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);

    @Modifying
    @Query("update Address a set a.isDefault = false where a.userId = :userId")
    void clearDefault(@Param("userId") Long userId);
}
