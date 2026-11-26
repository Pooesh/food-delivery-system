
package com.fooddelivery.service;

import com.fooddelivery.dto.payment.PaymentRequest;
import com.fooddelivery.dto.payment.PaymentResponse;
import com.fooddelivery.dto.payment.PaymentStatusUpdateRequest;

import com.fooddelivery.entity.Order;
import com.fooddelivery.entity.OrderStatus;
import com.fooddelivery.entity.Payment;
import com.fooddelivery.entity.PaymentMethod;
import com.fooddelivery.entity.PaymentStatus;

import com.fooddelivery.repository.OrderRepository;
import com.fooddelivery.repository.PaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
    }

    // Create a payment for an order
    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) {

        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot pay for a cancelled order");
        }

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot initiate payment for a delivered order");
        }

        boolean alreadyPaid =
                paymentRepository.existsByOrder_IdAndStatus(
                        order.getId(),
                        PaymentStatus.SUCCESS);

        if (alreadyPaid) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This order already has a successful payment");
        }

        PaymentMethod method = request.getPaymentMethod();

        PaymentStatus status =
                method == PaymentMethod.CASH_ON_DELIVERY
                        ? PaymentStatus.PENDING
                        : PaymentStatus.SUCCESS;

        Payment payment = new Payment(
                order,
                order.getTotalAmount(),
                method,
                status);

        Payment savedPayment = paymentRepository.save(payment);

        // Confirm the order after successful online payment
        // or when the customer selects Cash on Delivery.
        if (status == PaymentStatus.SUCCESS ||
                method == PaymentMethod.CASH_ON_DELIVERY) {

            confirmOrderIfPending(order);
        }

        return toResponse(savedPayment);
    }

    // Get payment by payment ID
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"));

        return toResponse(payment);
    }

    // Get all payments associated with an order
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByOrder(Long orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found");
        }

        return paymentRepository
                .findByOrder_IdOrderByCreatedAtDesc(orderId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Convert Payment entity into PaymentResponse DTO
    private PaymentResponse toResponse(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getCreatedAt(),
                payment.getUpdatedAt());
    }

    // Update payment status
    @Transactional
    public PaymentResponse updatePaymentStatus(
            Long paymentId,
            PaymentStatusUpdateRequest request) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"));

        PaymentStatus currentStatus = payment.getStatus();
        PaymentStatus newStatus = request.getStatus();

        if (currentStatus == newStatus) {
            return toResponse(payment);
        }

        // Validate payment status transitions
        boolean validTransition =
                (currentStatus == PaymentStatus.PENDING
                        && (newStatus == PaymentStatus.SUCCESS
                        || newStatus == PaymentStatus.FAILED))
                        || (currentStatus == PaymentStatus.SUCCESS
                        && newStatus == PaymentStatus.REFUNDED);

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment status transition: "
                            + currentStatus + " to " + newStatus);
        }

        if (newStatus == PaymentStatus.SUCCESS) {

            if (payment.getOrder().getStatus() == OrderStatus.CANCELLED) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot mark payment successful for a cancelled order");
            }

            boolean anotherSuccessfulPayment =
                    paymentRepository.existsByOrder_IdAndStatus(
                            payment.getOrder().getId(),
                            PaymentStatus.SUCCESS);

            if (anotherSuccessfulPayment) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This order already has a successful payment");
            }
        }

        payment.setStatus(newStatus);

        Payment updatedPayment = paymentRepository.save(payment);

        // Confirm the order when payment becomes successful.
        if (newStatus == PaymentStatus.SUCCESS) {
            confirmOrderIfPending(payment.getOrder());
        }

        return toResponse(updatedPayment);
    }

    // Confirm an order only if its current status is PENDING
    private void confirmOrderIfPending(Order order) {

        if (order.getStatus() == OrderStatus.PENDING) {

            order.setStatus(OrderStatus.CONFIRMED);

            orderRepository.save(order);
        }
    }
}
