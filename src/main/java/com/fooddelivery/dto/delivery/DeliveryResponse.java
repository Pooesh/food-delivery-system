
package com.fooddelivery.dto.delivery;

import com.fooddelivery.entity.DeliveryStatus;
import java.time.LocalDateTime;

public class DeliveryResponse {

    private Long id;
    private Long orderId;
    private Long deliveryPartnerId;
    private String deliveryPartnerName;
    private DeliveryStatus status;
    private LocalDateTime assignedAt;
    private LocalDateTime pickedUpAt;
    private LocalDateTime deliveredAt;

    public DeliveryResponse(
            Long id,
            Long orderId,
            Long deliveryPartnerId,
            String deliveryPartnerName,
            DeliveryStatus status,
            LocalDateTime assignedAt,
            LocalDateTime pickedUpAt,
            LocalDateTime deliveredAt) {
        this.id = id;
        this.orderId = orderId;
        this.deliveryPartnerId = deliveryPartnerId;
        this.deliveryPartnerName = deliveryPartnerName;
        this.status = status;
        this.assignedAt = assignedAt;
        this.pickedUpAt = pickedUpAt;
        this.deliveredAt = deliveredAt;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getDeliveryPartnerId() { return deliveryPartnerId; }
    public String getDeliveryPartnerName() { return deliveryPartnerName; }
    public DeliveryStatus getStatus() { return status; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public LocalDateTime getPickedUpAt() { return pickedUpAt; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
}
