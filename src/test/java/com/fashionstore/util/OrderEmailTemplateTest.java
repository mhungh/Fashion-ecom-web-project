package com.fashionstore.util;

import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.EmailNotification;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class OrderEmailTemplateTest {
    private EmailNotification mail(OrderStatus status) {
        return new EmailNotification(1, 1, status, "buyer@example.invalid", "ORD-TEST",
                new BigDecimal("1377000.00"), "Quần jeans Relaxed x 3\nÁo <script> & \"cotton\" x 1",
                "Demo <Express>", "TRACK-EMAIL", 1, UUID.randomUUID());
    }

    @Test void rendersAllThreeEventsAndFormatsMoney() {
        for (OrderStatus status : new OrderStatus[]{OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPED}) {
            String html = OrderEmailTemplate.render(mail(status));
            assertTrue(html.contains("MỘC"));
            assertTrue(html.contains("ORD-TEST"));
            assertTrue(html.contains("Quần jeans Relaxed x 3"));
            assertTrue(html.contains("1.377.000 ₫"));
            assertTrue(OrderEmailTemplate.subject(mail(status)).endsWith("ORD-TEST"));
            assertEquals(status == OrderStatus.SHIPPED, html.contains("TRACK-EMAIL"));
        }
        assertTrue(OrderEmailTemplate.subject(mail(OrderStatus.CONFIRMED)).contains("xác nhận"));
        assertTrue(OrderEmailTemplate.subject(mail(OrderStatus.SHIPPED)).contains("xuất kho"));
    }

    @Test void escapesAllCustomerControlledContent() {
        String html = OrderEmailTemplate.render(mail(OrderStatus.SHIPPED));
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt; &amp; &quot;cotton&quot;"));
        assertTrue(html.contains("Demo &lt;Express&gt;"));
        assertFalse(html.contains("buyer@example.invalid"));
    }
}
