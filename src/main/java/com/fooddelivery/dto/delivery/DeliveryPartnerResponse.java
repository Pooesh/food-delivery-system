
package com.fooddelivery.dto.delivery;

public class DeliveryPartnerResponse {

    private Long id;
    private String name;
    private String phone;
    private boolean available;

    public DeliveryPartnerResponse(
            Long id,
            String name,
            String phone,
            boolean available) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.available = available;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isAvailable() {
        return available;
    }
}
