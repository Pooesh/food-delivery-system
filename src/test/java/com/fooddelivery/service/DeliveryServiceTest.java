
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryPartnerRepository partnerRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private DeliveryService deliveryService;

    private Order order;
    private DeliveryPartner partner;
    private Delivery delivery;

    @BeforeEach
    void setUp() {
        order = mock(Order.class);
        partner = mock(DeliveryPartner.class);

        // Use a real Delivery object so status and timestamp changes
        // are reflected correctly in the response.
        delivery = new Delivery();
        delivery.setOrder(order);
        delivery.setDeliveryPartner(partner);
        delivery.setStatus(DeliveryStatus.ASSIGNED);

        // Shared stubbings are lenient because not every test
        // needs to use all of them.
        lenient().when(order.getId()).thenReturn(10L);
        lenient().when(order.getStatus())
                .thenReturn(OrderStatus.PREPARING);

        lenient().when(partner.getId()).thenReturn(3L);
        lenient().when(partner.getName()).thenReturn("Rahul");
        lenient().when(partner.isAvailable()).thenReturn(true);
    }

    private DeliveryRequest createDeliveryRequest() {
        DeliveryRequest request = new DeliveryRequest();
        request.setOrderId(10L);
        request.setDeliveryPartnerId(3L);
        return request;
    }

    private DeliveryStatusUpdateRequest createStatusRequest(
            DeliveryStatus status) {

        DeliveryStatusUpdateRequest request =
                new DeliveryStatusUpdateRequest();

        request.setStatus(status);
        return request;
    }

    private void mockSuccessfulAssignment() {
        when(orderRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(order));

        when(partnerRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(partner));

        when(deliveryRepository.findByOrder_Id(10L))
                .thenReturn(Optional.empty());

        when(deliveryRepository
                .existsByDeliveryPartner_IdAndStatusIn(
                        eq(3L), anyList()))
                .thenReturn(false);

        when(deliveryRepository.save(any(Delivery.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void assignDeliverySuccessfully() {

        mockSuccessfulAssignment();

        DeliveryResponse response =
                deliveryService.assignDelivery(createDeliveryRequest());

        assertNotNull(response);
        assertEquals(DeliveryStatus.ASSIGNED, response.getStatus());
        assertEquals(10L, response.getOrderId());
        assertEquals(3L, response.getDeliveryPartnerId());
        assertEquals("Rahul", response.getDeliveryPartnerName());

        verify(partner).setAvailable(false);
        verify(partnerRepository).save(partner);
    }

    @Test
    void assignDeliveryWhenOrderDoesNotExist() {

        when(orderRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deliveryService.assignDelivery(
                        createDeliveryRequest()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void assignDeliveryWhenOrderIsNotPreparing() {

        when(orderRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(order));

        when(partnerRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(partner));

        when(order.getStatus()).thenReturn(OrderStatus.CONFIRMED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deliveryService.assignDelivery(
                        createDeliveryRequest()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void assignDeliveryWhenPartnerIsUnavailable() {

        when(orderRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(order));

        when(partnerRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(partner));

        when(partner.isAvailable()).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deliveryService.assignDelivery(
                        createDeliveryRequest()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void cancelAssignedDeliverySuccessfully() {

        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.of(delivery));

        when(partnerRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(partner));

        when(deliveryRepository.save(delivery))
                .thenReturn(delivery);

        DeliveryResponse response =
                deliveryService.cancelDelivery(2L);

        assertNotNull(response);
        assertEquals(DeliveryStatus.CANCELLED, response.getStatus());

        verify(partner).setAvailable(true);
        verify(partnerRepository).save(partner);
    }

    @Test
    void cancelDeliveryWhenDeliveryDoesNotExist() {

        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deliveryService.cancelDelivery(2L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void cancelDeliveryAfterPickupShouldFail() {

        delivery.setStatus(DeliveryStatus.PICKED_UP);

        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.of(delivery));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deliveryService.cancelDelivery(2L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(partnerRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void cancelDeliveryWhenOrderIsNotPreparingShouldFail() {

        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.of(delivery));

        when(order.getStatus()).thenReturn(OrderStatus.DELIVERED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deliveryService.cancelDelivery(2L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void updateDeliveryStatusToPickedUpSuccessfully() {

        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.of(delivery));

        when(deliveryRepository.save(delivery))
                .thenReturn(delivery);

        DeliveryResponse response =
                deliveryService.updateDeliveryStatus(
                        2L,
                        createStatusRequest(DeliveryStatus.PICKED_UP));

        assertEquals(DeliveryStatus.PICKED_UP, response.getStatus());
        assertNotNull(response.getPickedUpAt());
    }

    @Test
    void updateDeliveryStatusToOutForDeliverySuccessfully() {

        // Valid transition: PICKED_UP -> OUT_FOR_DELIVERY
        delivery.setStatus(DeliveryStatus.PICKED_UP);

        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.of(delivery));

        when(deliveryRepository.save(delivery))
                .thenReturn(delivery);

        DeliveryResponse response =
                deliveryService.updateDeliveryStatus(
                        2L,
                        createStatusRequest(
                                DeliveryStatus.OUT_FOR_DELIVERY));

        verify(order).setStatus(OrderStatus.OUT_FOR_DELIVERY);
        verify(orderRepository).save(order);

        assertEquals(
                DeliveryStatus.OUT_FOR_DELIVERY,
                response.getStatus());
    }

    @Test
    void updateDeliveryStatusToDeliveredSuccessfully() {

        // Valid transition: OUT_FOR_DELIVERY -> DELIVERED
        delivery.setStatus(DeliveryStatus.OUT_FOR_DELIVERY);

        when(order.getStatus())
                .thenReturn(OrderStatus.OUT_FOR_DELIVERY);

        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.of(delivery));

        when(deliveryRepository.save(delivery))
                .thenReturn(delivery);

        DeliveryResponse response =
                deliveryService.updateDeliveryStatus(
                        2L,
                        createStatusRequest(DeliveryStatus.DELIVERED));

        verify(order).setStatus(OrderStatus.DELIVERED);
        verify(partner).setAvailable(true);
        verify(partnerRepository).save(partner);

        assertEquals(DeliveryStatus.DELIVERED, response.getStatus());
        assertNotNull(response.getDeliveredAt());
    }

    @Test
    void invalidDeliveryStatusTransitionShouldFail() {

        // Current status is ASSIGNED.
        // ASSIGNED -> DELIVERED is not a valid transition.
        when(deliveryRepository.findById(2L))
                .thenReturn(Optional.of(delivery));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deliveryService.updateDeliveryStatus(
                        2L,
                        createStatusRequest(DeliveryStatus.DELIVERED)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
