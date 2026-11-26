
package com.fooddelivery.service;

import com.fooddelivery.dto.delivery.DeliveryRequest;
import com.fooddelivery.dto.delivery.DeliveryResponse;
import com.fooddelivery.dto.delivery.DeliveryStatusUpdateRequest;
import com.fooddelivery.entity.Delivery;
import com.fooddelivery.entity.DeliveryPartner;
import com.fooddelivery.entity.DeliveryStatus;
import com.fooddelivery.entity.Order;
import com.fooddelivery.entity.OrderStatus;
import com.fooddelivery.repository.DeliveryPartnerRepository;
import com.fooddelivery.repository.DeliveryRepository;
import com.fooddelivery.repository.OrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final OrderRepository orderRepository;

    public DeliveryService(
            DeliveryRepository deliveryRepository,
            DeliveryPartnerRepository partnerRepository,
            OrderRepository orderRepository) {
        this.deliveryRepository = deliveryRepository;
        this.partnerRepository = partnerRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public DeliveryResponse assignDelivery(DeliveryRequest request) {

        // Step 1: Lock the order first.
        Order order = orderRepository.findByIdForUpdate(request.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        // Step 2: Lock the delivery partner.
        DeliveryPartner partner =
                partnerRepository.findByIdForUpdate(request.getDeliveryPartnerId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Delivery partner not found"));

        // Step 3: Validate order status.
        if (order.getStatus() != OrderStatus.PREPARING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Delivery can only be assigned when the order is PREPARING");
        }

        // Step 4: Prevent duplicate delivery for the same order.
        if (deliveryRepository.findByOrder_Id(order.getId()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A delivery already exists for this order");
        }

        // Step 5: Check partner availability.
        if (!partner.isAvailable()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery partner is not available");
        }

        // Step 6: Check for existing active deliveries.
        List<DeliveryStatus> activeStatuses = List.of(
                DeliveryStatus.ASSIGNED,
                DeliveryStatus.PICKED_UP,
                DeliveryStatus.OUT_FOR_DELIVERY
        );

        if (deliveryRepository.existsByDeliveryPartner_IdAndStatusIn(
                partner.getId(), activeStatuses)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery partner already has an active delivery");
        }

        // Step 7: Create delivery.
        Delivery delivery = new Delivery();
        delivery.setOrder(order);
        delivery.setDeliveryPartner(partner);
        delivery.setStatus(DeliveryStatus.ASSIGNED);

        Delivery savedDelivery = deliveryRepository.save(delivery);

        // Step 8: Mark partner unavailable.
        partner.setAvailable(false);
        partnerRepository.save(partner);

        return toResponse(savedDelivery);
    }

    public DeliveryResponse getDeliveryById(Long id) {

        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Delivery not found"));

        return toResponse(delivery);
    }

    public DeliveryResponse getDeliveryByOrderId(Long orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Order not found");
        }

        Delivery delivery = deliveryRepository.findByOrder_Id(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No delivery found for this order"));

        return toResponse(delivery);
    }

    public List<DeliveryResponse> getDeliveriesByPartner(Long partnerId) {

        if (!partnerRepository.existsById(partnerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Delivery partner not found");
        }

        return deliveryRepository
                .findByDeliveryPartner_IdOrderByAssignedAtDesc(partnerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DeliveryResponse updateDeliveryStatus(
            Long id, DeliveryStatusUpdateRequest request) {

        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Delivery not found"));

        DeliveryStatus current = delivery.getStatus();
        DeliveryStatus next = request.getStatus();

        if (current == next) {
            return toResponse(delivery);
        }

        boolean validTransition =
                (current == DeliveryStatus.ASSIGNED
                        && next == DeliveryStatus.PICKED_UP)
                        || (current == DeliveryStatus.PICKED_UP
                        && next == DeliveryStatus.OUT_FOR_DELIVERY)
                        || (current == DeliveryStatus.OUT_FOR_DELIVERY
                        && next == DeliveryStatus.DELIVERED);

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid delivery status transition: "
                            + current + " to " + next);
        }

        Order order = delivery.getOrder();

        if (next == DeliveryStatus.OUT_FOR_DELIVERY) {
            if (order.getStatus() != OrderStatus.PREPARING) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Order must be PREPARING before it goes out for delivery");
            }

            order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
            orderRepository.save(order);
        }

        if (next == DeliveryStatus.DELIVERED) {
            if (order.getStatus() != OrderStatus.OUT_FOR_DELIVERY) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Order must be OUT_FOR_DELIVERY before delivery completion");
            }

            order.setStatus(OrderStatus.DELIVERED);
            orderRepository.save(order);

            DeliveryPartner partner = delivery.getDeliveryPartner();
            partner.setAvailable(true);
            partnerRepository.save(partner);

            delivery.setDeliveredAt(LocalDateTime.now());
        }

        if (next == DeliveryStatus.PICKED_UP) {
            delivery.setPickedUpAt(LocalDateTime.now());
        }

        delivery.setStatus(next);

        return toResponse(deliveryRepository.save(delivery));
    }

    // Cancel an assigned delivery.
    @Transactional
    public DeliveryResponse cancelDelivery(Long id) {

        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Delivery not found"));

        if (delivery.getStatus() != DeliveryStatus.ASSIGNED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only ASSIGNED deliveries can be cancelled");
        }

        Order order = delivery.getOrder();

        if (order.getStatus() != OrderStatus.PREPARING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only deliveries for PREPARING orders can be cancelled");
        }

        // Lock the partner before making them available again.
        DeliveryPartner partner =
                partnerRepository.findByIdForUpdate(
                                delivery.getDeliveryPartner().getId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Delivery partner not found"));

        // Cancel delivery.
        delivery.setStatus(DeliveryStatus.CANCELLED);

        // Release delivery partner.
        partner.setAvailable(true);
        partnerRepository.save(partner);

        return toResponse(deliveryRepository.save(delivery));
    }

    private DeliveryResponse toResponse(Delivery delivery) {
        return new DeliveryResponse(
                delivery.getId(),
                delivery.getOrder().getId(),
                delivery.getDeliveryPartner().getId(),
                delivery.getDeliveryPartner().getName(),
                delivery.getStatus(),
                delivery.getAssignedAt(),
                delivery.getPickedUpAt(),
                delivery.getDeliveredAt()
        );
    }
}
