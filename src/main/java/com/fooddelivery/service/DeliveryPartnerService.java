
package com.fooddelivery.service;

import com.fooddelivery.dto.delivery.DeliveryPartnerRequest;
import com.fooddelivery.dto.delivery.DeliveryPartnerResponse;
import com.fooddelivery.dto.delivery.PartnerAvailabilityRequest;
import com.fooddelivery.entity.DeliveryPartner;
import com.fooddelivery.entity.DeliveryStatus;
import com.fooddelivery.repository.DeliveryPartnerRepository;
import com.fooddelivery.repository.DeliveryRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DeliveryPartnerService {

    private final DeliveryPartnerRepository partnerRepository;
    private final DeliveryRepository deliveryRepository;

    public DeliveryPartnerService(
            DeliveryPartnerRepository partnerRepository,
            DeliveryRepository deliveryRepository) {
        this.partnerRepository = partnerRepository;
        this.deliveryRepository = deliveryRepository;
    }

    @Transactional
    public DeliveryPartnerResponse createPartner(
            DeliveryPartnerRequest request) {

        if (partnerRepository.existsByPhone(request.getPhone())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A delivery partner with this phone number already exists");
        }

        DeliveryPartner partner = new DeliveryPartner();
        partner.setName(request.getName());
        partner.setPhone(request.getPhone());
        partner.setAvailable(true);

        try {
            return toResponse(partnerRepository.saveAndFlush(partner));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A delivery partner with this phone number already exists");
        }
    }

    public List<DeliveryPartnerResponse> getAllPartners() {
        return partnerRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public DeliveryPartnerResponse getPartnerById(Long id) {
        DeliveryPartner partner = findPartner(id);
        return toResponse(partner);
    }

    public List<DeliveryPartnerResponse> getAvailablePartners() {
        return partnerRepository.findByAvailableTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DeliveryPartnerResponse updateAvailability(
            Long id, PartnerAvailabilityRequest request) {

        DeliveryPartner partner = findPartner(id);
        boolean requestedAvailability = request.getAvailable();

        if (requestedAvailability) {
            List<DeliveryStatus> activeStatuses = List.of(
                    DeliveryStatus.ASSIGNED,
                    DeliveryStatus.PICKED_UP,
                    DeliveryStatus.OUT_FOR_DELIVERY
            );

            boolean hasActiveDelivery =
                    deliveryRepository
                            .existsByDeliveryPartner_IdAndStatusIn(
                                    id, activeStatuses);

            if (hasActiveDelivery) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot mark partner available while they have an active delivery");
            }
        }

        partner.setAvailable(requestedAvailability);
        return toResponse(partnerRepository.save(partner));
    }

    private DeliveryPartner findPartner(Long id) {
        return partnerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery partner not found"));
    }

    private DeliveryPartnerResponse toResponse(
            DeliveryPartner partner) {
        return new DeliveryPartnerResponse(
                partner.getId(),
                partner.getName(),
                partner.getPhone(),
                partner.isAvailable()
        );
    }
}
