package com.foodapp.order.web;

import com.foodapp.order.dto.OrderDtos.NotificationResponse;
import com.foodapp.order.service.NotificationService;
import com.foodapp.user.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Works for every role (customer, restaurant, partner, admin). */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) { this.service = service; }

    @GetMapping
    public List<NotificationResponse> list(@AuthenticationPrincipal AuthUser au,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return service.list(au.id(), page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread(@AuthenticationPrincipal AuthUser au) {
        return Map.of("unread", service.unreadCount(au.id()));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) { service.markRead(au.id(), id); }

    @PostMapping("/read-all")
    public Map<String, Integer> readAll(@AuthenticationPrincipal AuthUser au) {
        return Map.of("updated", service.markAllRead(au.id()));
    }
}
