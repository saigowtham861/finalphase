package com.foodapp.delivery.web;

import com.foodapp.delivery.dto.DeliveryDtos.*;
import com.foodapp.delivery.service.DeliveryService;
import com.foodapp.delivery.service.PartnerService;
import com.foodapp.user.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Delivery-partner app APIs. /api/v1/partner/** requires ROLE_PARTNER (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/partner")
public class PartnerController {
    private final PartnerService partners;
    private final DeliveryService deliveries;

    public PartnerController(PartnerService partners, DeliveryService deliveries) {
        this.partners = partners;
        this.deliveries = deliveries;
    }

    @PostMapping("/profile")
    public PartnerResponse register(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody PartnerRequest req) {
        return partners.register(au.id(), req);
    }

    @GetMapping("/profile")
    public PartnerResponse profile(@AuthenticationPrincipal AuthUser au) { return partners.me(au.id()); }

    @PatchMapping("/status")
    public PartnerResponse status(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody PartnerStatusRequest req) {
        return partners.setStatus(au.id(), req.status());
    }

    /** Send every ~5 seconds while online. */
    @PostMapping("/location")
    public Map<String, String> location(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody LocationRequest req) {
        partners.updateLocation(au.id(), req.lat(), req.lng());
        return Map.of("status", "ok");
    }

    @GetMapping("/offers/current")
    public ResponseEntity<OfferResponse> offer(@AuthenticationPrincipal AuthUser au) {
        OfferResponse o = deliveries.currentOffer(au.id());
        return o == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(o);
    }

    @PostMapping("/offers/{orderId}/accept")
    public DeliveryResponse accept(@AuthenticationPrincipal AuthUser au, @PathVariable Long orderId) {
        return deliveries.acceptOffer(au.id(), orderId);
    }

    @PostMapping("/offers/{orderId}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decline(@AuthenticationPrincipal AuthUser au, @PathVariable Long orderId) {
        deliveries.declineOffer(au.id(), orderId);
    }

    @GetMapping("/deliveries/current")
    public ResponseEntity<DeliveryResponse> current(@AuthenticationPrincipal AuthUser au) {
        DeliveryResponse d = deliveries.currentDelivery(au.id());
        return d == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(d);
    }

    @PostMapping("/deliveries/{orderId}/pickup")
    public DeliveryResponse pickup(@AuthenticationPrincipal AuthUser au, @PathVariable Long orderId) {
        return deliveries.pickup(au.id(), orderId);
    }

    @PostMapping("/deliveries/{orderId}/deliver")
    public DeliveryResponse deliver(@AuthenticationPrincipal AuthUser au, @PathVariable Long orderId) {
        return deliveries.deliver(au.id(), orderId);
    }

    @GetMapping("/earnings")
    public EarningsResponse earnings(@AuthenticationPrincipal AuthUser au) { return deliveries.earnings(au.id()); }
}
