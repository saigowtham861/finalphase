package com.foodapp.delivery.web;

import com.foodapp.delivery.dto.DeliveryDtos.AdminDeliveryRow;
import com.foodapp.delivery.dto.DeliveryDtos.PartnerResponse;
import com.foodapp.delivery.entity.DeliveryStatus;
import com.foodapp.delivery.service.DeliveryService;
import com.foodapp.delivery.service.PartnerService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin view of partners and deliveries. /api/v1/admin/** requires ROLE_ADMIN. */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminDeliveryController {
    private final PartnerService partners;
    private final DeliveryService deliveries;

    public AdminDeliveryController(PartnerService partners, DeliveryService deliveries) {
        this.partners = partners;
        this.deliveries = deliveries;
    }

    @GetMapping("/partners")
    public List<PartnerResponse> partners() { return partners.listAll(); }

    @GetMapping("/deliveries")
    public List<AdminDeliveryRow> deliveries(@RequestParam(required = false) DeliveryStatus status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return deliveries.adminList(status, page, size);
    }
}
