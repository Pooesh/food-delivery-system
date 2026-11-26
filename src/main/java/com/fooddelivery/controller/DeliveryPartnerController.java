
package com.fooddelivery.controller;

import com.fooddelivery.dto.delivery.DeliveryPartnerRequest;
import com.fooddelivery.dto.delivery.DeliveryPartnerResponse;
import com.fooddelivery.dto.delivery.PartnerAvailabilityRequest;
import com.fooddelivery.service.DeliveryPartnerService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/delivery-partners")
public class DeliveryPartnerController {

    private final DeliveryPartnerService partnerService;

    public DeliveryPartnerController(
            DeliveryPartnerService partnerService) {
        this.partnerService = partnerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryPartnerResponse createPartner(
            @Valid @RequestBody DeliveryPartnerRequest request) {
        return partnerService.createPartner(request);
    }

    @GetMapping
    public List<DeliveryPartnerResponse> getAllPartners() {
        return partnerService.getAllPartners();
    }

    @GetMapping("/available")
    public List<DeliveryPartnerResponse> getAvailablePartners() {
        return partnerService.getAvailablePartners();
    }

    @GetMapping("/{id}")
    public DeliveryPartnerResponse getPartnerById(
            @PathVariable Long id) {
        return partnerService.getPartnerById(id);
    }

    @PatchMapping("/{id}/availability")
    public DeliveryPartnerResponse updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody PartnerAvailabilityRequest request) {
        return partnerService.updateAvailability(id, request);
    }
}
