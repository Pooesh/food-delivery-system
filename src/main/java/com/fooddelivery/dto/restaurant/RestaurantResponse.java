
package com.fooddelivery.dto.restaurant;

public class RestaurantResponse {

    private Long id;
    private String name;
    private String address;
    private String phone;
    private boolean active;

    public RestaurantResponse() {
    }

    public RestaurantResponse(
            Long id,
            String name,
            String address,
            String phone,
            boolean active) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
