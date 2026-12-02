package com.foodapp.delivery.web;

import com.foodapp.delivery.dto.DeliveryDtos.TrackingView;
import com.foodapp.delivery.service.TrackingService;
import com.foodapp.user.security.AuthUser;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Customer live tracking. /api/v1/orders/** requires ROLE_CUSTOMER (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/orders/{orderId}")
public class TrackingController {
    private final TrackingService tracking;

    public TrackingController(TrackingService tracking) { this.tracking = tracking; }

    /** Poll this every few seconds, or use the SSE stream below. */
    @GetMapping("/tracking")
    public TrackingView track(@AuthenticationPrincipal AuthUser au, @PathVariable Long orderId) {
        return tracking.track(au.id(), orderId);
    }

    /** Server-Sent Events: snapshot, then "location" (every partner ping) and "status" events. Send the Bearer header. */
    @GetMapping(value = "/track/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal AuthUser au, @PathVariable Long orderId) {
        return tracking.stream(au.id(), orderId);
    }
}
