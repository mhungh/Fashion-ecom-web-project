package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderModelTest {
    @Test void lineAndOrderTotalsUseImmutablePurchaseSnapshots() {
        OrderItem item = new OrderItem(1, 7, 11, "TEE-M-BLK", "Tee", "Black", "M",
                new BigDecimal("100000.00"), 2);
        Order order = new Order(7, "ORD-7", 3, null, OrderStatus.PENDING,
                new BigDecimal("200000.00"), new BigDecimal("20000.00"),
                new BigDecimal("15000.00"), new BigDecimal("195000.00"),
                "Gift recipient", "0123456789", "Snapshot address", OffsetDateTime.now(), OffsetDateTime.now());
        order.setItems(List.of(item));

        assertEquals(new BigDecimal("200000.00"), item.lineTotal());
        assertEquals(new BigDecimal("200000.00"), order.calculate());
        assertEquals(new BigDecimal("195000.00"), Order.calculatePayableAmount(
                order.subtotal(), order.discount(), order.shippingFee()));
        assertEquals("Snapshot address", order.shippingAddress());
        assertThrows(UnsupportedOperationException.class, () -> order.getItems().clear());
        OrderItem otherOrderItem = new OrderItem(2, 8, 12, "TEE-L-BLK", "Tee", "Black", "L",
                new BigDecimal("100000.00"), 1);
        assertThrows(IllegalArgumentException.class, () -> order.setItems(List.of(otherOrderItem)));
    }

    @Test void totalCannotBeCalculatedBeforeItemsAreLoaded() {
        Order order = new Order(7, "ORD-7", 3, null, OrderStatus.PENDING,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                "Recipient", "0123456789", "Address", null, null);
        assertThrows(IllegalStateException.class, order::calculate);
    }

    @Test void itemRejectsInvalidQuantityAndPrice() {
        assertThrows(IllegalArgumentException.class, () -> new OrderItem(1, 1, 1, "SKU", "Name",
                null, null, BigDecimal.ONE, 0));
        assertThrows(IllegalArgumentException.class, () -> new OrderItem(1, 1, 1, "SKU", "Name",
                null, null, new BigDecimal("-1"), 1));
    }

    @Test void jacksonKeepsFlatOrderAndLineItemProperties() throws Exception {
        OrderItem item = new OrderItem(1, 7, 11, "TEE-M-BLK", "Tee", "Black", "M",
                new BigDecimal("100000.00"), 2);
        Order order = new Order(7, "ORD-7", 3, null, OrderStatus.PENDING,
                new BigDecimal("200000.00"), new BigDecimal("20000.00"),
                new BigDecimal("15000.00"), new BigDecimal("195000.00"),
                "Gift recipient", "0123456789", "Snapshot address", OffsetDateTime.now(), OffsetDateTime.now());
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        JsonNode orderJson = mapper.valueToTree(order);
        JsonNode itemJson = mapper.valueToTree(item);
        assertEquals("Gift recipient", orderJson.get("recipientName").asText());
        assertEquals(0, new BigDecimal("195000.00").compareTo(orderJson.get("total").decimalValue()));
        assertFalse(orderJson.has("items"));
        assertEquals(0, new BigDecimal("200000.00").compareTo(itemJson.get("lineTotal").decimalValue()));
        assertEquals("TEE-M-BLK", itemJson.get("sku").asText());
    }
}
