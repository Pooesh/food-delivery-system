
package com.fooddelivery.service;

import com.fooddelivery.dto.menu.MenuItemRequest;
import com.fooddelivery.dto.menu.MenuItemResponse;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.repository.MenuItemRepository;
import com.fooddelivery.repository.RestaurantRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MenuService {

    private final MenuItemRepository menuItemRepository;
    private final RestaurantRepository restaurantRepository;

    public MenuService(
            MenuItemRepository menuItemRepository,
            RestaurantRepository restaurantRepository) {
        this.menuItemRepository = menuItemRepository;
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional
    public MenuItemResponse createMenuItem(
            Long restaurantId,
            MenuItemRequest request) {

        Restaurant restaurant = findRestaurantOrThrow(restaurantId);

        if (!restaurant.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot add menu items to an inactive restaurant"
            );
        }

        MenuItem menuItem = new MenuItem(
                request.getName().trim(),
                normalizeDescription(request.getDescription()),
                request.getPrice(),
                restaurant
        );

        return mapToResponse(menuItemRepository.save(menuItem));
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> getMenuByRestaurant(Long restaurantId) {
        findRestaurantOrThrow(restaurantId);

        return menuItemRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MenuItemResponse getMenuItemById(Long id) {
        return mapToResponse(findMenuItemOrThrow(id));
    }

    @Transactional
    public MenuItemResponse updateMenuItem(
            Long id,
            MenuItemRequest request) {

        MenuItem menuItem = findMenuItemOrThrow(id);

        menuItem.setName(request.getName().trim());
        menuItem.setDescription(
                normalizeDescription(request.getDescription())
        );
        menuItem.setPrice(request.getPrice());

        return mapToResponse(menuItemRepository.save(menuItem));
    }

    @Transactional
    public MenuItemResponse updateAvailability(
            Long id,
            boolean available) {

        MenuItem menuItem = findMenuItemOrThrow(id);

        if (available && !menuItem.getRestaurant().isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot enable an item for an inactive restaurant"
            );
        }

        menuItem.setAvailable(available);

        return mapToResponse(menuItemRepository.save(menuItem));
    }

    private Restaurant findRestaurantOrThrow(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Restaurant not found with id: " + id
                ));
    }

    private MenuItem findMenuItemOrThrow(Long id) {
        return menuItemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Menu item not found with id: " + id
                ));
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    private MenuItemResponse mapToResponse(MenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getPrice(),
                item.isAvailable(),
                item.getRestaurant().getId()
        );
    }
}
