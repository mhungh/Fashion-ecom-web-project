package com.fashionstore.model;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InventoryModelTest {
    @Test void reservationReleaseAndDispatchPreserveAvailableStock() {
        InventoryItem item = item(5, 0);
        item.reserve(2);
        assertEquals(3, item.available());
        assertThrows(IllegalStateException.class, () -> item.reserve(4));

        item.release(1);
        assertEquals(4, item.available());
        item.reserve(3);
        item.deduct(4);
        assertEquals(1, item.onHand());
        assertEquals(0, item.reserved());
        assertEquals(1, item.available());
    }

    @Test void adjustmentsCanBeNegativeOnlyWhenHeldStockRemainsCovered() {
        InventoryItem item = item(5, 2);
        item.adjustOnHand(-3);
        assertEquals(2, item.onHand());
        assertThrows(IllegalStateException.class, () -> item.adjustOnHand(-1));
        assertThrows(IllegalArgumentException.class, () -> item.adjustOnHand(0));
    }

    @Test void restockDetectsOverflowAndRejectsNonpositiveQuantities() {
        InventoryItem item = item(Integer.MAX_VALUE, 0);
        assertThrows(IllegalStateException.class, () -> item.restock(1));
        assertThrows(IllegalArgumentException.class, () -> item.restock(0));
    }

    @Test void inventoryCoordinatesOperationsByVariantWithoutExposingMutableList() {
        Inventory inventory = new Inventory(1, "Central", OffsetDateTime.now());
        inventory.setItems(List.of(item(5, 1)));
        inventory.reserve(9, 2);

        assertEquals(2, inventory.available(9));
        assertThrows(UnsupportedOperationException.class, () -> inventory.getItems().clear());
        assertThrows(IllegalArgumentException.class, () -> inventory.available(10));
    }

    @Test void invalidInitialStockInvariantIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> item(1, 2));
        assertThrows(IllegalArgumentException.class, () -> item(-1, 0));
    }

    private static InventoryItem item(int onHand, int reserved) {
        return new InventoryItem(1, 1, 9, "SKU-9", onHand, reserved, OffsetDateTime.now());
    }
}
