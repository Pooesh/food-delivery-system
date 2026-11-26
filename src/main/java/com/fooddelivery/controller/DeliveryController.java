
package com.fooddelivery.controller;

import com.fooddelivery.dto.delivery.DeliveryRequest;
import com.fooddelivery.dto.delivery.DeliveryResponse;
import com.fooddelivery.dto.delivery.DeliveryStatusUpdateRequest;
import com.fooddelivery.service.DeliveryService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryResponse assignDelivery(
            @Valid @RequestBody DeliveryRequest request) {
        return deliveryService.assignDelivery(request);
    }

    @GetMapping("/{id}")
    public DeliveryResponse getDeliveryById(
            @PathVariable Long id) {
        return deliveryService.getDeliveryById(id);
    }

    @GetMapping("/order/{orderId}")
    public DeliveryResponse getDeliveryByOrderId(
            @PathVariable Long orderId) {
        return deliveryService.getDeliveryByOrderId(orderId);
    }

    @GetMapping("/partner/{partnerId}")
    public List<DeliveryResponse> getDeliveriesByPartner(
            @PathVariable Long partnerId) {
        return deliveryService.getDeliveriesByPartner(partnerId);
    }

    @PatchMapping("/{id}/status")
    public DeliveryResponse updateDeliveryStatus(
            @PathVariable Long id,
            @Valid @RequestBody DeliveryStatusUpdateRequest request) {
        return deliveryService.updateDeliveryStatus(id, request);
    }

    // Cancel an assigned delivery.
    @PatchMapping("/{id}/cancel")
    public DeliveryResponse cancelDelivery(
            @PathVariable Long id) {
        return deliveryService.cancelDelivery(id);
    }
}
