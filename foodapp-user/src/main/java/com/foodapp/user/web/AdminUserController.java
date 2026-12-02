package com.foodapp.user.web;

import com.foodapp.common.ApiException;
import com.foodapp.user.dto.AuthDtos.UserDto;
import com.foodapp.user.entity.Role;
import com.foodapp.user.entity.User;
import com.foodapp.user.repo.UserRepository;
import com.foodapp.user.security.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin user management. /api/v1/admin/** requires ROLE_ADMIN (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {
    public record ActiveRequest(@NotNull Boolean active) {}

    private final UserRepository users;

    public AdminUserController(UserRepository users) { this.users = users; }

    @GetMapping
    public List<UserDto> list(@RequestParam(required = false) Role role,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) throw ApiException.badRequest("Invalid paging (size 1-100)");
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var result = role == null ? users.findAll(pageable) : users.findByRole(role, pageable);
        return result.stream()
                .map(u -> new UserDto(u.getId(), u.getName(), u.getPhone(), u.getEmail(), u.getRole())).toList();
    }

    @PatchMapping("/{id}/active")
    public UserDto setActive(@AuthenticationPrincipal AuthUser au, @PathVariable Long id,
                             @Valid @RequestBody ActiveRequest req) {
        if (au.id().equals(id)) throw ApiException.badRequest("You cannot change your own status");
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        u.setActive(req.active());
        u = users.save(u);
        return new UserDto(u.getId(), u.getName(), u.getPhone(), u.getEmail(), u.getRole());
    }
}
