package com.foodapp.user.repo;

import com.foodapp.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.foodapp.user.entity.Role;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByPhone(String phone);
    Page<User> findByRole(Role role, Pageable pageable);
}
