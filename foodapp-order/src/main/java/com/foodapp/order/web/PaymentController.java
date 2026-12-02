package com.foodapp.order.web;

import com.foodapp.order.dto.OrderDtos.OrderResponse;
import com.foodapp.order.service.PaymentService;
import com.foodapp.user.security.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) { this.payments = payments; }

    /** Gateway webhook (public, signature-verified). Configure this URL in the Razorpay dashboard. */
    @PostMapping("/webhook")
    public Map<String, String> webhook(@RequestBody String body,
                                       @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        payments.handleWebhook(body, signature);
        return Map.of("status", "ok");
    }

    /** Dev only (provider=mock): simulate the customer paying (success=true) or failing (success=false). */
    @PostMapping("/mock/{orderId}/confirm")
    public OrderResponse mockConfirm(@AuthenticationPrincipal AuthUser au, @PathVariable Long orderId,
                                     @RequestParam(defaultValue = "true") boolean success) {
        return payments.mockConfirm(au.id(), orderId, success);
    }
}
