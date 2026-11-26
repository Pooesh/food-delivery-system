package com.fooddelivery.controller;

import com.fooddelivery.dto.payment.PaymentRequest;
import com.fooddelivery.dto.payment.PaymentResponse;
import com.fooddelivery.service.PaymentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.fooddelivery.dto.payment.PaymentStatusUpdateRequest;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Initiate a simulated payment
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse createPayment(
            @Valid @RequestBody PaymentRequest request) {
        return paymentService.createPayment(request);
    }

    // Retrieve payment by payment ID
    @GetMapping("/{id}")
    public PaymentResponse getPaymentById(
            @PathVariable("id") Long id) {
        return paymentService.getPaymentById(id);
    }

    // Retrieve payment history for an order
    @GetMapping("/order/{orderId}")
    public List<PaymentResponse> getPaymentsByOrder(
            @PathVariable("orderId") Long orderId) {
        return paymentService.getPaymentsByOrder(orderId);
    }

    @PatchMapping("/{id}/status")
    public PaymentResponse updatePaymentStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody PaymentStatusUpdateRequest request) {

        return paymentService.updatePaymentStatus(id, request);
    }

}