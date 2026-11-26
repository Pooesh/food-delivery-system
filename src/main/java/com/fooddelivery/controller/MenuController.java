
package com.fooddelivery.controller;

import com.fooddelivery.dto.menu.MenuItemRequest;
import com.fooddelivery.dto.menu.MenuItemResponse;
import com.fooddelivery.service.MenuService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @PostMapping("/api/restaurants/{restaurantId}/menu-items")
    public ResponseEntity<MenuItemResponse> createMenuItem(
            @PathVariable Long restaurantId,
            @Valid @RequestBody MenuItemRequest request) {

        MenuItemResponse response =
                menuService.createMenuItem(restaurantId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/restaurants/{restaurantId}/menu-items")
    public ResponseEntity<List<MenuItemResponse>> getMenuByRestaurant(
            @PathVariable Long restaurantId) {

        return ResponseEntity.ok(
                menuService.getMenuByRestaurant(restaurantId)
        );
    }

    @GetMapping("/api/menu-items/{id}")
    public ResponseEntity<MenuItemResponse> getMenuItemById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                menuService.getMenuItemById(id)
        );
    }

    @PutMapping("/api/menu-items/{id}")
    public ResponseEntity<MenuItemResponse> updateMenuItem(
            @PathVariable Long id,
            @Valid @RequestBody MenuItemRequest request) {

        return ResponseEntity.ok(
                menuService.updateMenuItem(id, request)
        );
    }

    @PatchMapping("/api/menu-items/{id}/availability")
    public ResponseEntity<MenuItemResponse> updateAvailability(
            @PathVariable Long id,
            @RequestParam boolean available) {

        return ResponseEntity.ok(
                menuService.updateAvailability(id, available)
        );
    }
}
