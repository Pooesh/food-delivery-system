
package com.fooddelivery.service;

import com.fooddelivery.dto.order.OrderItemRequest;
import com.fooddelivery.dto.order.OrderItemResponse;
import com.fooddelivery.dto.order.OrderRequest;
import com.fooddelivery.dto.order.OrderResponse;
import com.fooddelivery.entity.*;
import com.fooddelivery.repository.*;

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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @InjectMocks
    private OrderService orderService;

    private User user;
    private Restaurant restaurant;
    private MenuItem menuItem;

    @BeforeEach
    void setUp() {
        user = mock(User.class);
        restaurant = mock(Restaurant.class);
        menuItem = mock(MenuItem.class);

        lenient().when(user.getId()).thenReturn(1L);

        lenient().when(restaurant.getId()).thenReturn(1L);
        lenient().when(restaurant.isActive()).thenReturn(true);

        lenient().when(menuItem.getId()).thenReturn(100L);
        lenient().when(menuItem.getName()).thenReturn("Chicken Biryani");
        lenient().when(menuItem.getPrice())
                .thenReturn(new BigDecimal("249.00"));
        lenient().when(menuItem.isAvailable()).thenReturn(true);
        lenient().when(menuItem.getRestaurant()).thenReturn(restaurant);
    }

    private OrderItemRequest createItemRequest(
            Long menuItemId, Integer quantity) {

        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setMenuItemId(menuItemId);
        itemRequest.setQuantity(quantity);

        return itemRequest;
    }

    private OrderRequest createOrderRequest() {
        OrderRequest request = new OrderRequest();
        request.setUserId(1L);
        request.setRestaurantId(1L);
        request.setItems(List.of(createItemRequest(100L, 2)));

        return request;
    }

    private Order createExistingOrder(OrderStatus status) {
        Order order = new Order();

        order.setUser(user);
        order.setRestaurant(restaurant);
        order.setStatus(status);
        order.setTotalAmount(new BigDecimal("498.00"));

        return order;
    }

    private void mockOrderCreation() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(restaurantRepository.findById(1L))
                .thenReturn(Optional.of(restaurant));

        when(menuItemRepository.findById(100L))
                .thenReturn(Optional.of(menuItem));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    // CREATE ORDER TESTS

    @Test
    void createOrderSuccessfully() {
        mockOrderCreation();

        OrderResponse response =
                orderService.createOrder(createOrderRequest());

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
        assertEquals(1L, response.getRestaurantId());
        assertEquals(OrderStatus.PENDING, response.getStatus());
        assertEquals(
                new BigDecimal("498.00"),
                response.getTotalAmount());

        assertEquals(1, response.getItems().size());

        OrderItemResponse itemResponse = response.getItems().get(0);

        assertEquals(100L, itemResponse.getMenuItemId());
        assertEquals("Chicken Biryani", itemResponse.getMenuItemName());
        assertEquals(2, itemResponse.getQuantity());
        assertEquals(
                new BigDecimal("249.00"),
                itemResponse.getUnitPrice());
        assertEquals(
                new BigDecimal("498.00"),
                itemResponse.getSubtotal());

        verify(orderRepository, times(2)).save(any(Order.class));
    }

    @Test
    void createOrderCalculatesTotalForMultipleItems() {
        mockOrderCreation();

        MenuItem secondMenuItem = mock(MenuItem.class);

        when(secondMenuItem.getId()).thenReturn(101L);
        when(secondMenuItem.getName()).thenReturn("Cold Drink");
        when(secondMenuItem.getPrice())
                .thenReturn(new BigDecimal("100.00"));
        when(secondMenuItem.isAvailable()).thenReturn(true);
        when(secondMenuItem.getRestaurant()).thenReturn(restaurant);

        when(menuItemRepository.findById(101L))
                .thenReturn(Optional.of(secondMenuItem));

        OrderRequest request = new OrderRequest();
        request.setUserId(1L);
        request.setRestaurantId(1L);
        request.setItems(List.of(
                createItemRequest(100L, 2),
                createItemRequest(101L, 1)
        ));

        OrderResponse response = orderService.createOrder(request);

        assertEquals(
                new BigDecimal("598.00"),
                response.getTotalAmount());

        assertEquals(2, response.getItems().size());
    }

    @Test
    void createOrderWhenUserDoesNotExist() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.createOrder(createOrderRequest()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(restaurantRepository);
    }

    @Test
    void createOrderWhenRestaurantDoesNotExist() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(restaurantRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.createOrder(createOrderRequest()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void createOrderWhenRestaurantIsInactive() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(restaurantRepository.findById(1L))
                .thenReturn(Optional.of(restaurant));

        when(restaurant.isActive()).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.createOrder(createOrderRequest()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verifyNoInteractions(menuItemRepository);
    }

    @Test
    void createOrderWhenMenuItemDoesNotExist() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(restaurantRepository.findById(1L))
                .thenReturn(Optional.of(restaurant));

        when(menuItemRepository.findById(100L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.createOrder(createOrderRequest()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void createOrderWhenMenuItemIsUnavailable() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(restaurantRepository.findById(1L))
                .thenReturn(Optional.of(restaurant));

        when(menuItemRepository.findById(100L))
                .thenReturn(Optional.of(menuItem));

        when(menuItem.isAvailable()).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.createOrder(createOrderRequest()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void createOrderWhenMenuItemBelongsToAnotherRestaurant() {
        Restaurant anotherRestaurant = mock(Restaurant.class);
        when(anotherRestaurant.getId()).thenReturn(2L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(restaurantRepository.findById(1L))
                .thenReturn(Optional.of(restaurant));

        when(menuItemRepository.findById(100L))
                .thenReturn(Optional.of(menuItem));

        when(menuItem.getRestaurant()).thenReturn(anotherRestaurant);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.createOrder(createOrderRequest()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    // GET ORDER TESTS

    @Test
    void getOrderByIdSuccessfully() {
        Order order = createExistingOrder(OrderStatus.PENDING);

        when(orderRepository.findById(10L))
                .thenReturn(Optional.of(order));

        OrderResponse response = orderService.getOrderById(10L);

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
        assertEquals(1L, response.getRestaurantId());
        assertEquals(OrderStatus.PENDING, response.getStatus());
    }

    @Test
    void getOrderByIdWhenOrderDoesNotExist() {
        when(orderRepository.findById(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.getOrderById(10L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getOrdersByUserSuccessfully() {
        Order firstOrder = createExistingOrder(OrderStatus.PENDING);
        Order secondOrder = createExistingOrder(OrderStatus.CONFIRMED);

        when(userRepository.existsById(1L)).thenReturn(true);

        when(orderRepository.findByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(firstOrder, secondOrder));

        List<OrderResponse> responses =
                orderService.getOrdersByUser(1L);

        assertEquals(2, responses.size());
        assertEquals(OrderStatus.PENDING, responses.get(0).getStatus());
        assertEquals(OrderStatus.CONFIRMED, responses.get(1).getStatus());
    }

    @Test
    void getOrdersByUserWhenUserDoesNotExist() {
        when(userRepository.existsById(1L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.getOrdersByUser(1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(orderRepository, never())
                .findByUserIdOrderByCreatedAtDesc(anyLong());
    }

    // UPDATE ORDER STATUS TESTS

    @Test
    void updateOrderStatusSuccessfully() {
        Order order = createExistingOrder(OrderStatus.PENDING);

        when(orderRepository.findById(10L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(order)).thenReturn(order);

        OrderResponse response =
                orderService.updateOrderStatus(
                        10L, OrderStatus.CONFIRMED);

        assertEquals(OrderStatus.CONFIRMED, response.getStatus());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());

        verify(orderRepository).save(order);
    }

    @Test
    void updateOrderStatusWhenOrderDoesNotExist() {
        when(orderRepository.findById(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.updateOrderStatus(
                        10L, OrderStatus.CONFIRMED));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateOrderStatusWithInvalidTransition() {
        Order order = createExistingOrder(OrderStatus.PENDING);

        when(orderRepository.findById(10L))
                .thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.updateOrderStatus(
                        10L, OrderStatus.DELIVERED));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void updateOrderStatusToSameStatusSuccessfully() {
        Order order = createExistingOrder(OrderStatus.PENDING);

        when(orderRepository.findById(10L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(order)).thenReturn(order);

        OrderResponse response =
                orderService.updateOrderStatus(
                        10L, OrderStatus.PENDING);

        assertEquals(OrderStatus.PENDING, response.getStatus());
        verify(orderRepository).save(order);
    }

    // CANCEL ORDER TESTS

    @Test
    void cancelPendingOrderSuccessfully() {
        Order order = createExistingOrder(OrderStatus.PENDING);

        when(orderRepository.findById(10L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(order)).thenReturn(order);

        OrderResponse response = orderService.cancelOrder(10L);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void cancelConfirmedOrderSuccessfully() {
        Order order = createExistingOrder(OrderStatus.CONFIRMED);

        when(orderRepository.findById(10L))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(order)).thenReturn(order);

        OrderResponse response = orderService.cancelOrder(10L);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
    }

    @Test
    void cancelOrderWhenOrderIsPreparingShouldFail() {
        Order order = createExistingOrder(OrderStatus.PREPARING);

        when(orderRepository.findById(10L))
                .thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.cancelOrder(10L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(orderRepository, never()).save(any(Order.class));
    }
}
