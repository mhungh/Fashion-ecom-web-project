package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Order(long id, String orderNumber, long customerId, Long paymentId,
                    OrderStatus status, BigDecimal subtotal, BigDecimal discount,
                    BigDecimal shippingFee, BigDecimal total,
                    String recipientName, String recipientPhone, String shippingAddress,
                    OffsetDateTime createdAt, OffsetDateTime updatedAt) {}
