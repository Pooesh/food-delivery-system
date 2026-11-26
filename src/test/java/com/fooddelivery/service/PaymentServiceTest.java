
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private PaymentService paymentService;

    private Order order;

    @BeforeEach
    void setUp() {
        order = mock(Order.class);

        lenient().when(order.getId()).thenReturn(1L);
        lenient().when(order.getTotalAmount())
                .thenReturn(new BigDecimal("498.00"));
        lenient().when(order.getStatus())
                .thenReturn(OrderStatus.PENDING);
    }

    // --------------------------------------------------
    // CREATE PAYMENT TESTS
    // --------------------------------------------------

    @Test
    void createUpiPaymentSuccessfully() {

        PaymentRequest request =
                createPaymentRequest(PaymentMethod.UPI);

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        when(paymentRepository.existsByOrder_IdAndStatus(
                1L, PaymentStatus.SUCCESS))
                .thenReturn(false);

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response =
                paymentService.createPayment(request);

        assertNotNull(response);
        assertEquals(1L, response.getOrderId());
        assertEquals(new BigDecimal("498.00"), response.getAmount());
        assertEquals(PaymentMethod.UPI, response.getPaymentMethod());
        assertEquals(PaymentStatus.SUCCESS, response.getStatus());

        verify(order).setStatus(OrderStatus.CONFIRMED);
        verify(orderRepository).save(order);
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void createCashOnDeliveryPaymentSuccessfully() {

        PaymentRequest request =
                createPaymentRequest(PaymentMethod.CASH_ON_DELIVERY);

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        when(paymentRepository.existsByOrder_IdAndStatus(
                1L, PaymentStatus.SUCCESS))
                .thenReturn(false);

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response =
                paymentService.createPayment(request);

        assertNotNull(response);
        assertEquals(PaymentStatus.PENDING, response.getStatus());
        assertEquals(
                PaymentMethod.CASH_ON_DELIVERY,
                response.getPaymentMethod());

        verify(order).setStatus(OrderStatus.CONFIRMED);
        verify(orderRepository).save(order);
    }

    @Test
    void createPaymentWhenOrderDoesNotExistShouldFail() {

        PaymentRequest request =
                createPaymentRequest(PaymentMethod.UPI);

        when(orderRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void createPaymentForCancelledOrderShouldFail() {

        PaymentRequest request =
                createPaymentRequest(PaymentMethod.UPI);

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        when(order.getStatus()).thenReturn(OrderStatus.CANCELLED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void createPaymentForDeliveredOrderShouldFail() {

        PaymentRequest request =
                createPaymentRequest(PaymentMethod.UPI);

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        when(order.getStatus()).thenReturn(OrderStatus.DELIVERED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void createPaymentWhenOrderAlreadyPaidShouldFail() {

        PaymentRequest request =
                createPaymentRequest(PaymentMethod.UPI);

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        when(paymentRepository.existsByOrder_IdAndStatus(
                1L, PaymentStatus.SUCCESS))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    // --------------------------------------------------
    // GET PAYMENT TESTS
    // --------------------------------------------------

    @Test
    void getPaymentByIdSuccessfully() {

        Payment payment = mock(Payment.class);

        when(payment.getId()).thenReturn(10L);
        when(payment.getOrder()).thenReturn(order);
        when(payment.getAmount()).thenReturn(new BigDecimal("498.00"));
        when(payment.getPaymentMethod()).thenReturn(PaymentMethod.UPI);
        when(payment.getStatus()).thenReturn(PaymentStatus.SUCCESS);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        PaymentResponse response =
                paymentService.getPaymentById(10L);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals(1L, response.getOrderId());
        assertEquals(new BigDecimal("498.00"), response.getAmount());
        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
    }

    @Test
    void getPaymentByIdWhenPaymentDoesNotExistShouldFail() {

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.getPaymentById(10L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getPaymentsByOrderSuccessfully() {

        Payment payment1 = createPayment(PaymentStatus.SUCCESS);
        Payment payment2 = createPayment(PaymentStatus.REFUNDED);

        when(orderRepository.existsById(1L)).thenReturn(true);

        when(paymentRepository.findByOrder_IdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(payment1, payment2));

        List<PaymentResponse> responses =
                paymentService.getPaymentsByOrder(1L);

        assertEquals(2, responses.size());
        assertEquals(PaymentStatus.SUCCESS, responses.get(0).getStatus());
        assertEquals(PaymentStatus.REFUNDED, responses.get(1).getStatus());
    }

    @Test
    void getPaymentsByOrderWhenOrderDoesNotExistShouldFail() {

        when(orderRepository.existsById(1L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.getPaymentsByOrder(1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(paymentRepository, never())
                .findByOrder_IdOrderByCreatedAtDesc(1L);
    }

    // --------------------------------------------------
    // UPDATE PAYMENT STATUS TESTS
    // --------------------------------------------------

    @Test
    void updatePaymentFromPendingToSuccessSuccessfully() {

        Payment payment = createPayment(PaymentStatus.PENDING);

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.SUCCESS);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.existsByOrder_IdAndStatus(
                1L, PaymentStatus.SUCCESS))
                .thenReturn(false);

        when(paymentRepository.save(payment)).thenReturn(payment);

        PaymentResponse response =
                paymentService.updatePaymentStatus(10L, request);

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());

        verify(order).setStatus(OrderStatus.CONFIRMED);
        verify(orderRepository).save(order);
        verify(paymentRepository).save(payment);
    }

    @Test
    void updatePaymentFromPendingToFailedSuccessfully() {

        Payment payment = createPayment(PaymentStatus.PENDING);

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.FAILED);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.save(payment)).thenReturn(payment);

        PaymentResponse response =
                paymentService.updatePaymentStatus(10L, request);

        assertEquals(PaymentStatus.FAILED, response.getStatus());

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void updatePaymentFromSuccessToRefundedSuccessfully() {

        Payment payment = createPayment(PaymentStatus.SUCCESS);

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.REFUNDED);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.save(payment)).thenReturn(payment);

        PaymentResponse response =
                paymentService.updatePaymentStatus(10L, request);

        assertEquals(PaymentStatus.REFUNDED, response.getStatus());
    }

    @Test
    void updatePaymentToSameStatusShouldReturnCurrentPayment() {

        Payment payment = createPayment(PaymentStatus.SUCCESS);

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.SUCCESS);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        PaymentResponse response =
                paymentService.updatePaymentStatus(10L, request);

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void updatePaymentWithInvalidTransitionShouldFail() {

        Payment payment = createPayment(PaymentStatus.FAILED);

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.REFUNDED);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.updatePaymentStatus(10L, request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void updatePaymentWhenPaymentDoesNotExistShouldFail() {

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.SUCCESS);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.updatePaymentStatus(10L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updatePaymentToSuccessForCancelledOrderShouldFail() {

        Payment payment = createPayment(PaymentStatus.PENDING);

        when(order.getStatus()).thenReturn(OrderStatus.CANCELLED);

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.SUCCESS);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.updatePaymentStatus(10L, request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void updatePaymentToSuccessWhenAnotherSuccessfulPaymentExistsShouldFail() {

        Payment payment = createPayment(PaymentStatus.PENDING);

        PaymentStatusUpdateRequest request =
                createStatusRequest(PaymentStatus.SUCCESS);

        when(paymentRepository.findById(10L))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.existsByOrder_IdAndStatus(
                1L, PaymentStatus.SUCCESS))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.updatePaymentStatus(10L, request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    // --------------------------------------------------
    // TEST HELPERS
    // --------------------------------------------------

    private Payment createPayment(PaymentStatus status) {

        return new Payment(
                order,
                new BigDecimal("498.00"),
                PaymentMethod.UPI,
                status);
    }

    private PaymentRequest createPaymentRequest(PaymentMethod method) {

        PaymentRequest request = new PaymentRequest();
        request.setOrderId(1L);
        request.setPaymentMethod(method);

        return request;
    }

    private PaymentStatusUpdateRequest createStatusRequest(
            PaymentStatus status) {

        PaymentStatusUpdateRequest request =
                new PaymentStatusUpdateRequest();

        request.setStatus(status);

        return request;
    }
}
