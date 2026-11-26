
package com.fooddelivery.dto.delivery;

import jakarta.validation.constraints.NotNull;

public class PartnerAvailabilityRequest {

    @NotNull(message = "Availability is required")
    private Boolean available;

    public PartnerAvailabilityRequest() {
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }
}
