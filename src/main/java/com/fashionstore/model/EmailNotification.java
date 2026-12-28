package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record EmailNotification(long id, long orderId, OrderStatus eventType, String recipientEmail,
                                String orderNumber, BigDecimal orderTotal, String itemSummary,
                                String carrier, String trackingNumber, int attempts, UUID claimToken,
                                List<Item> items) {
    public EmailNotification {
        items = List.copyOf(items);
    }

    public EmailNotification(long id, long orderId, OrderStatus eventType, String recipientEmail,
                             String orderNumber, BigDecimal orderTotal, String itemSummary,
                             String carrier, String trackingNumber, int attempts, UUID claimToken) {
        this(id, orderId, eventType, recipientEmail, orderNumber, orderTotal, itemSummary,
                carrier, trackingNumber, attempts, claimToken, List.of());
    }

    public record Item(String productName, String sku, int quantity, BigDecimal unitPrice,
                       String imageUrl) {}
}
