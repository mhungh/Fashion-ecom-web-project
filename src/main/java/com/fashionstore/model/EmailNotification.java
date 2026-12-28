package com.fashionstore.model;

import com.fashionstore.enums.EmailEvent;
import java.math.BigDecimal;
import java.util.UUID;

public record EmailNotification(long id, long orderId, EmailEvent eventType, String recipientEmail,
                                String orderNumber, BigDecimal orderTotal, String itemSummary,
                                String carrier, String trackingNumber, int attempts, UUID claimToken) {}
