package com.fashionstore.model;

import com.fashionstore.enums.ShipmentStatus;
import java.time.OffsetDateTime;

public record Shipment(long id, long orderId, String carrier, String trackingNumber,
                       ShipmentStatus status, OffsetDateTime shippedAt,
                       OffsetDateTime deliveredAt, OffsetDateTime updatedAt) {}
