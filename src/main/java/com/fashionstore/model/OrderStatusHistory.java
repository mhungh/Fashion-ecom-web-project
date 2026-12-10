package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import java.time.OffsetDateTime;

public record OrderStatusHistory(long id, long orderId, OrderStatus fromStatus,
                                 OrderStatus toStatus, Long changedByStaffId,
                                 String reason, OffsetDateTime changedAt) {}
