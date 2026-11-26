
package com.fooddelivery.repository;

import com.fooddelivery.entity.Delivery;
import com.fooddelivery.entity.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryRepository
        extends JpaRepository<Delivery, Long> {

    Optional<Delivery> findByOrder_Id(Long orderId);

    List<Delivery> findByDeliveryPartner_IdOrderByAssignedAtDesc(
            Long deliveryPartnerId);

    boolean existsByDeliveryPartner_IdAndStatusIn(
            Long deliveryPartnerId,
            List<DeliveryStatus> statuses);
}
