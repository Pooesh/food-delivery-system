
package com.fooddelivery.dto.restaurant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RestaurantRequest {

    @NotBlank(message = "Restaurant name is required")
    @Size(max = 100, message = "Restaurant name must not exceed 100 characters")
    private String name;

    @NotBlank(message = "Restaurant address is required")
    @Size(max = 255, message = "Restaurant address must not exceed 255 characters")
    private String address;

    @NotBlank(message = "Restaurant phone is required")
    @Size(max = 20, message = "Restaurant phone must not exceed 20 characters")
    private String phone;

    public RestaurantRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
