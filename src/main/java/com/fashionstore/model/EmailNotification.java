package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record EmailNotification(long id, long orderId, OrderStatus eventType, String recipientEmail,
                                String orderNumber, BigDecimal orderTotal, String itemSummary,
                                String carrier, String trackingNumber, int attempts, UUID claimToken) {}
