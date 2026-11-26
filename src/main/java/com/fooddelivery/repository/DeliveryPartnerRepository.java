
package com.fooddelivery.repository;

import com.fooddelivery.entity.DeliveryPartner;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DeliveryPartnerRepository
        extends JpaRepository<DeliveryPartner, Long> {

    boolean existsByPhone(String phone);

    List<DeliveryPartner> findByAvailableTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM DeliveryPartner p WHERE p.id = :id")
    Optional<DeliveryPartner> findByIdForUpdate(@Param("id") Long id);
}
