package com.fashionstore.util;

import com.fashionstore.enums.EmailEvent;
import com.fashionstore.model.EmailNotification;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class OrderEmailTemplateTest {
    private EmailNotification mail(EmailEvent status) {
        return new EmailNotification(1, 1, status, "buyer@example.invalid", "ORD-TEST",
                new BigDecimal("1377000.00"), "Quần jeans Relaxed x 3\nÁo <script> & \"cotton\" x 1",
                "Demo <Express>", "TRACK-EMAIL", 1, UUID.randomUUID());
    }

    @Test void rendersAllEventsAndFormatsMoney() {
        for (EmailEvent status : EmailEvent.values()) {
            String html = OrderEmailTemplate.render(mail(status));
            assertTrue(html.contains("MỘC"));
            assertTrue(html.contains("ORD-TEST"));
            assertTrue(html.contains("Quần jeans Relaxed x 3"));
            assertTrue(html.contains("1.377.000 ₫"));
            assertTrue(OrderEmailTemplate.subject(mail(status)).endsWith("ORD-TEST"));
            assertEquals(status == EmailEvent.SHIPPED, html.contains("TRACK-EMAIL"));
        }
        assertTrue(OrderEmailTemplate.subject(mail(EmailEvent.CONFIRMED)).contains("xác nhận"));
        assertTrue(OrderEmailTemplate.subject(mail(EmailEvent.SHIPPED)).contains("xuất kho"));
    }

    @Test void rendersRefundNotice() {
        String html = OrderEmailTemplate.render(mail(EmailEvent.REFUNDED));
        assertTrue(OrderEmailTemplate.subject(mail(EmailEvent.REFUNDED)).contains("hoàn tiền"));
        assertTrue(html.contains("ĐÃ HOÀN TIỀN"));
        assertTrue(html.contains("Số tiền hoàn"));
        assertFalse(html.contains("Tổng thanh toán"));
    }

    @Test void escapesAllCustomerControlledContent() {
        String html = OrderEmailTemplate.render(mail(EmailEvent.SHIPPED));
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt; &amp; &quot;cotton&quot;"));
        assertTrue(html.contains("Demo &lt;Express&gt;"));
        assertFalse(html.contains("buyer@example.invalid"));
    }
}
