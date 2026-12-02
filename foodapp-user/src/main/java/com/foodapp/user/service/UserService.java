package com.foodapp.user.service;

import com.foodapp.common.ApiException;
import com.foodapp.user.dto.AuthDtos.UserDto;
import com.foodapp.user.dto.UserDtos.UpdateProfileRequest;
import com.foodapp.user.entity.User;
import com.foodapp.user.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) { this.users = users; }

    public UserDto me(Long id) { return toDto(find(id)); }

    @Transactional
    public UserDto update(Long id, UpdateProfileRequest req) {
        User u = find(id);
        u.setName(req.name().trim());
        u.setEmail(req.email() == null || req.email().isBlank() ? null : req.email().trim());
        return toDto(users.save(u));
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private UserDto toDto(User u) {
        return new UserDto(u.getId(), u.getName(), u.getPhone(), u.getEmail(), u.getRole());
    }
}
