package com.fooddelivery.repository;

import com.fooddelivery.entity.Payment;
import com.fooddelivery.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    List<Payment> findByOrder_IdOrderByCreatedAtDesc(
            Long orderId);

    boolean existsByOrder_IdAndStatus(
            Long orderId,
            PaymentStatus status);
}