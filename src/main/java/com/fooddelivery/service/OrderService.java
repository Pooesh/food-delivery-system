package com.fooddelivery.service;

import com.fooddelivery.dto.order.OrderItemRequest;
import com.fooddelivery.dto.order.OrderItemResponse;
import com.fooddelivery.dto.order.OrderRequest;
import com.fooddelivery.dto.order.OrderResponse;
import com.fooddelivery.entity.*;
import com.fooddelivery.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository,
            RestaurantRepository restaurantRepository,
            MenuItemRepository menuItemRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        Restaurant restaurant =
                restaurantRepository.findById(request.getRestaurantId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Restaurant not found"));

        if (!restaurant.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot place an order from an inactive restaurant");
        }

        Order order = new Order();
        order.setUser(user);
        order.setRestaurant(restaurant);
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(BigDecimal.ZERO);

        BigDecimal total = BigDecimal.ZERO;

        // Save first so the order gets its database ID.
        orderRepository.save(order);

        for (OrderItemRequest itemRequest : request.getItems()) {

            MenuItem menuItem = menuItemRepository
                    .findById(itemRequest.getMenuItemId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Menu item not found: "
                                    + itemRequest.getMenuItemId()));

            if (!menuItem.isAvailable()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Menu item is unavailable: " + menuItem.getName());
            }

            if (!Objects.equals(
                    menuItem.getRestaurant().getId(),
                    restaurant.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Menu item does not belong to the selected restaurant");
            }

            BigDecimal unitPrice = menuItem.getPrice();

            OrderItem orderItem = new OrderItem(
                    menuItem,
                    itemRequest.getQuantity(),
                    unitPrice);

            order.addItem(orderItem);
            total = total.add(
                    unitPrice.multiply(
                            BigDecimal.valueOf(itemRequest.getQuantity())));
        }

        order.setTotalAmount(total);

        // Cascade saves the order items with the order.
        Order savedOrder = orderRepository.save(order);

        return toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByUser(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found");
        }

        return orderRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId,
                                           OrderStatus newStatus) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        OrderStatus current = order.getStatus();

        if (!isValidTransition(current, newStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot change order status from "
                            + current + " to " + newStatus);
        }

        order.setStatus(newStatus);

        return toResponse(orderRepository.save(order));
    }

    private boolean isValidTransition(OrderStatus current,
                                      OrderStatus next) {

        if (current == next) {
            return true;
        }

        return switch (current) {
            case PENDING ->
                    next == OrderStatus.CONFIRMED
                            || next == OrderStatus.CANCELLED;
            case CONFIRMED ->
                    next == OrderStatus.PREPARING
                            || next == OrderStatus.CANCELLED;
            case PREPARING ->
                    next == OrderStatus.OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY ->
                    next == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    private OrderResponse toResponse(Order order) {

        List<OrderItemResponse> itemResponses =
                order.getItems().stream()
                        .map(item -> new OrderItemResponse(
                                item.getMenuItem().getId(),
                                item.getMenuItem().getName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getSubtotal()))
                        .toList();

        return new OrderResponse(
                order.getId(),
                order.getUser().getId(),
                order.getRestaurant().getId(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt(),
                itemResponses);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId) {

        OrderResponse order = getOrderById(orderId);

        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only pending or confirmed orders can be cancelled"
            );
        }

        return updateOrderStatus(orderId, OrderStatus.CANCELLED);
    }

}