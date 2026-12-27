package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderStatusHistoryTest {
    @Test void checkoutHistoryAllowsNoSourceStatusOrStaffActor() {
        OrderStatusHistory entry = new OrderStatusHistory(1, 2, null, OrderStatus.PENDING,
                null, "Created by checkout", OffsetDateTime.now());

        assertNull(entry.fromStatus());
        assertNull(entry.changedByStaffId());
        assertEquals(OrderStatus.PENDING, entry.toStatus());
    }

    @Test void historyRequiresAnActualStatusChange() {
        assertThrows(IllegalArgumentException.class, () -> new OrderStatusHistory(1, 2,
                OrderStatus.PENDING, OrderStatus.PENDING, 3L, "No change", OffsetDateTime.now()));
    }
}
