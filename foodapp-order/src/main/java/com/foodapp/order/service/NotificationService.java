package com.foodapp.order.service;

import com.foodapp.common.ApiException;
import com.foodapp.order.dto.OrderDtos.NotificationResponse;
import com.foodapp.order.entity.Notification;
import com.foodapp.order.repo.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository repo;

    public NotificationService(NotificationRepository repo) { this.repo = repo; }

    /** Stores an in-app notification. A push provider (FCM/OneSignal) can be plugged in here. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notify(Long userId, String title, String body, String type, Long orderId) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setBody(body);
        n.setType(type);
        n.setOrderId(orderId);
        repo.save(n);
        log.info("PUSH -> user {}: {} | {}", userId, title, body);
    }

    public List<NotificationResponse> list(Long userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw ApiException.badRequest("Invalid paging");
        return repo.findByUserIdOrderByIdDesc(userId, PageRequest.of(page, size)).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getTitle(), n.getBody(), n.getType(),
                        n.getOrderId(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    public long unreadCount(Long userId) { return repo.countByUserIdAndReadFalse(userId); }

    @Transactional
    public void markRead(Long userId, Long id) {
        Notification n = repo.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Notification not found"));
        n.setRead(true);
        repo.save(n);
    }

    @Transactional
    public int markAllRead(Long userId) { return repo.markAllRead(userId); }
}
