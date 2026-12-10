package com.fashionstore.service;

import com.fashionstore.enums.ShipmentStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShipmentServiceTest {
    @Test void failedShipmentCanRetryWithoutRedispatchTransition() {
        assertTrue(ShipmentService.isAllowed(ShipmentStatus.FAILED, ShipmentStatus.IN_TRANSIT));
        assertFalse(ShipmentService.isAllowed(ShipmentStatus.FAILED, ShipmentStatus.SHIPPED));
        assertFalse(ShipmentService.isAllowed(ShipmentStatus.FAILED, ShipmentStatus.DELIVERED));
    }

    @Test void terminalAndRepeatTransitionsAreRejected() {
        for (ShipmentStatus target : ShipmentStatus.values()) {
            assertFalse(ShipmentService.isAllowed(ShipmentStatus.DELIVERED, target));
            assertFalse(ShipmentService.isAllowed(ShipmentStatus.CANCELLED, target));
        }
        assertFalse(ShipmentService.isAllowed(ShipmentStatus.SHIPPED, ShipmentStatus.SHIPPED));
        assertFalse(ShipmentService.isAllowed(ShipmentStatus.IN_TRANSIT, ShipmentStatus.IN_TRANSIT));
    }

    @Test void activeShipmentCanDeliver() {
        assertTrue(ShipmentService.isAllowed(ShipmentStatus.SHIPPED, ShipmentStatus.DELIVERED));
        assertTrue(ShipmentService.isAllowed(ShipmentStatus.IN_TRANSIT, ShipmentStatus.DELIVERED));
    }

    @Test void pendingShipmentCannotBeCancelledDirectly() {
        assertFalse(ShipmentService.isAllowed(ShipmentStatus.PENDING, ShipmentStatus.CANCELLED),
                "Staff must cancel the whole order so reserved stock is released atomically");
    }
}
