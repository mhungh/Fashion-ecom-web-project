package com.fashionstore.util;

import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.EmailNotification;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EmailProductImagesTest {
    private static EmailNotification.Item item(String name, String sku, String image) {
        return new EmailNotification.Item(name, sku, 2, new BigDecimal("459000"), image);
    }

    private static EmailNotification mail(OrderStatus status, List<EmailNotification.Item> items) {
        return new EmailNotification(1, 5, com.fashionstore.enums.EmailEvent.valueOf(status.name()), "buyer@example.invalid", "ORD-IMAGE-TEST",
                new BigDecimal("1836000"), "Legacy item x 2", "Carrier", "TRACK-TEST",
                1, UUID.randomUUID(), items);
    }

    @Test void mixedItemsRetainTextAndOnlyRenderAvailableImage() {
        String url = "https://images.example.invalid/jeans.jpg?w=180&fit=crop";
        var items = List.of(item("Quần jeans <Relaxed>", "JEANS-XL", url),
                item("Áo cotton", "COTTON-M", null));
        for (OrderStatus status : List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPED)) {
            String html = OrderEmailTemplate.render(mail(status, items));
            assertEquals(1, html.split("<img ", -1).length - 1);
            assertTrue(html.contains("src=\"https://images.example.invalid/jeans.jpg?w=180&amp;fit=crop\""));
            assertTrue(html.contains("alt=\"Quần jeans &lt;Relaxed&gt;\""));
            assertTrue(html.contains("Quần jeans &lt;Relaxed&gt; x 2"));
            assertTrue(html.contains("Áo cotton x 2"));
            assertTrue(html.contains("COTTON-M"));
            assertTrue(html.contains("459.000 ₫"));
            assertTrue(html.contains("1.836.000 ₫"));
            assertFalse(html.contains("Legacy item"));
            assertEquals(status == OrderStatus.SHIPPED, html.contains("TRACK-TEST"));
        }
    }

    @Test void invalidImagesNeverSuppressProductsOrInjectHtml() {
        for (String url : List.of("", "http://example.invalid/a.jpg", "javascript:alert(1)",
                "data:image/png;base64,aaaa", "//example.invalid/a.jpg",
                "https://user:password@example.invalid/a.jpg", "https://example.invalid/\" onerror=\"alert(1)",
                "https://example.invalid/a.jpg#fragment")) {
            String html = OrderEmailTemplate.render(mail(OrderStatus.CONFIRMED,
                    List.of(item("Áo <script>", "SKU & 1", url))));
            assertFalse(html.contains("<img "), url);
            assertFalse(html.contains("<script>"), url);
            assertTrue(html.contains("Áo &lt;script&gt; x 2"), url);
            assertTrue(html.contains("SKU &amp; 1"), url);
        }
    }

    @Test void oldOutboxMessagesKeepTheirTextSummary() {
        String html = OrderEmailTemplate.render(mail(OrderStatus.CONFIRMED, List.of()));
        assertTrue(html.contains("Legacy item x 2"));
        assertFalse(html.contains("<img "));
    }
}
