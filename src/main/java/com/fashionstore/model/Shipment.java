package com.fashionstore.model;

import com.fashionstore.enums.ShipmentStatus;
import java.time.OffsetDateTime;

public class Shipment {
    private long id;
    private long orderId;
    private String carrier;
    private String trackingNumber;
    private ShipmentStatus status;
    private OffsetDateTime shippedAt;
    private OffsetDateTime deliveredAt;
    private OffsetDateTime updatedAt;

    public Shipment() {}

    public Shipment(long id, long orderId, String carrier, String trackingNumber,
                       ShipmentStatus status, OffsetDateTime shippedAt,
                       OffsetDateTime deliveredAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.orderId = orderId;
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.status = status;
        this.shippedAt = shippedAt;
        this.deliveredAt = deliveredAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long id() { return getId(); }

    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }
    public long orderId() { return getOrderId(); }

    public String getCarrier() { return carrier; }
    public void setCarrier(String carrier) { this.carrier = carrier; }
    public String carrier() { return getCarrier(); }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
    public String trackingNumber() { return getTrackingNumber(); }

    public ShipmentStatus getStatus() { return status; }
    public void setStatus(ShipmentStatus status) { this.status = status; }
    public ShipmentStatus status() { return getStatus(); }

    public OffsetDateTime getShippedAt() { return shippedAt; }
    public void setShippedAt(OffsetDateTime shippedAt) { this.shippedAt = shippedAt; }
    public OffsetDateTime shippedAt() { return getShippedAt(); }

    public OffsetDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(OffsetDateTime deliveredAt) { this.deliveredAt = deliveredAt; }
    public OffsetDateTime deliveredAt() { return getDeliveredAt(); }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public OffsetDateTime updatedAt() { return getUpdatedAt(); }
}
