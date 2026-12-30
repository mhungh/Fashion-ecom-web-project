package com.fashionstore.util;

import com.fashionstore.enums.EmailEvent;
import com.fashionstore.model.EmailNotification;
import java.math.BigDecimal;
import java.net.URI;
import java.text.NumberFormat;
import java.util.Locale;

public final class OrderEmailTemplate {
    private OrderEmailTemplate() {}

    public static String subject(EmailNotification mail) {
        return "MỘC | " + eventTitle(mail.eventType()) + " " + mail.orderNumber();
    }

    public static String render(EmailNotification mail) {
        String description = switch (mail.eventType()) {
            case PENDING -> "Cảm ơn bạn đã lựa chọn MỘC. Chúng tôi đã tiếp nhận đơn hàng và sẽ kiểm tra thông tin trước khi xác nhận.";
            case PAID -> "MỘC đã nhận được thanh toán qua VNPay cho đơn hàng của bạn. Chúng tôi sẽ xác nhận và chuẩn bị sản phẩm.";
            case CONFIRMED -> "Đơn hàng của bạn đã được xác nhận. MỘC đang chuẩn bị sản phẩm để sớm gửi đến bạn.";
            case SHIPPED -> "Đơn hàng của bạn đã được xuất kho. Bạn có thể sử dụng mã vận đơn bên dưới để theo dõi quá trình giao hàng.";
            case CANCELLED -> "Đơn hàng của bạn đã được hủy. Nếu bạn đã thanh toán qua VNPay, cửa hàng sẽ hoàn lại tiền cho bạn.";
            case REFUNDED -> "MỘC đã hoàn tiền cho đơn hàng đã hủy của bạn. Thời gian tiền về tài khoản tùy thuộc vào ngân hàng hoặc đơn vị thanh toán.";
        };

        String shipping = mail.eventType() == EmailEvent.SHIPPED
                ? shippingDetails(mail) : "";

        return """
                <!doctype html>
                <html lang="vi">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Thông báo đơn hàng | MỘC</title></head>
                <body style="margin:0;padding:0;background-color:#f3f1ed;color:#202420;font-family:Arial,sans-serif;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="background-color:#f3f1ed;">
                  <tr><td align="center" style="padding:24px 12px;">
                    <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="max-width:600px;background-color:#ffffff;border:1px solid #e5e2da;">
                      <tr><td align="center" style="background-color:#26392e;padding:28px 20px;color:#ffffff;">
                        <div style="font-family:Georgia,serif;font-size:36px;letter-spacing:7px;line-height:1.2;">MỘC</div>
                        <div style="margin-top:8px;font-size:11px;letter-spacing:3px;color:#e5e6dc;">FASHION STORE</div>
                      </td></tr>
                      <tr><td style="padding:30px 24px 14px;">
                        <div style="font-size:12px;letter-spacing:1px;font-weight:bold;color:#47634d;">%s</div>
                        <h1 style="margin:12px 0;font-family:Georgia,serif;font-size:29px;line-height:1.25;font-weight:normal;color:#202420;">%s</h1>
                        <p style="font-size:15px;line-height:1.7;margin:0 0 22px;color:#4a504a;">%s</p>
                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="background:#f5f4ef;">
                          <tr><td style="padding:15px 16px;font-size:12px;color:#535b53;">Mã đơn hàng
                            <div style="font-size:13px;font-weight:bold;color:#202420;margin-top:7px;overflow-wrap:anywhere;word-break:break-all;">%s</div>
                          </td></tr>
                        </table>
                        <h2 style="font-size:16px;margin:26px 0 12px;">Thông tin đơn hàng</h2>
                        <table width="100%%" cellspacing="0" cellpadding="0" border="0" style="border-collapse:collapse;">
                          <thead><tr><th align="left" scope="col" style="padding:0 0 10px;color:#696d69;font-size:12px;border-bottom:1px solid #ddd;">Sản phẩm</th></tr></thead>
                          <tbody>%s</tbody>
                        </table>
                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="margin-top:18px;background-color:#edf0e9;">
                          <tr><td style="padding:17px 14px;font-size:14px;font-weight:bold;color:#26392e;">%s</td>
                          <td align="right" style="padding:17px 14px;font-size:19px;font-weight:bold;color:#26392e;white-space:nowrap;">%s</td></tr>
                        </table>
                        %s
                        <p style="font-size:14px;line-height:1.6;color:#4a504a;margin:26px 0 12px;">Cảm ơn bạn đã đồng hành cùng MỘC.</p>
                      </td></tr>
                      <tr><td align="center" style="border-top:1px solid #e5e2da;background-color:#faf9f6;padding:20px 16px;font-size:12px;color:#626862;line-height:1.6;">
                        MỘC Fashion Store<br>Email tự động về đơn hàng của bạn.
                      </td></tr>
                    </table>
                  </td></tr>
                </table>
                </body></html>
                """.formatted(statusLabel(mail.eventType()), eventTitle(mail.eventType()), description,
                escape(mail.orderNumber()), itemRows(mail),
                mail.eventType() == EmailEvent.REFUNDED ? "Số tiền hoàn" : "Tổng thanh toán",
                money(mail.orderTotal()), shipping);
    }

    private static String eventTitle(EmailEvent status) {
        return switch (status) {
            case PENDING -> "Đã tiếp nhận đơn hàng";
            case PAID -> "Đã thanh toán thành công";
            case CONFIRMED -> "Đơn hàng đã được xác nhận";
            case SHIPPED -> "Đơn hàng đã xuất kho";
            case CANCELLED -> "Đơn hàng đã được hủy";
            case REFUNDED -> "Đơn hàng đã được hoàn tiền";
        };
    }

    private static String statusLabel(EmailEvent status) {
        return switch (status) {
            case PENDING -> "CHỜ XÁC NHẬN";
            case PAID -> "ĐÃ THANH TOÁN";
            case CONFIRMED -> "ĐÃ XÁC NHẬN";
            case SHIPPED -> "ĐÃ XUẤT KHO";
            case CANCELLED -> "ĐÃ HỦY";
            case REFUNDED -> "ĐÃ HOÀN TIỀN";
        };
    }

    private static String itemRows(EmailNotification mail) {
        if (!mail.items().isEmpty()) {
            StringBuilder rows = new StringBuilder();
            for (EmailNotification.Item item : mail.items()) {
                String image = safeImageUrl(item.imageUrl());
                rows.append("<tr><td style=\"padding:13px 0;border-bottom:1px solid #eee;\">")
                    .append("<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" border=\"0\"><tr>");
                if (image != null) {
                    rows.append("<td width=\"88\" valign=\"top\" style=\"padding-right:12px;\">")
                        .append("<img width=\"76\" style=\"display:block;width:76px;max-width:76px;height:auto;border:0;\" src=\"")
                        .append(escape(image)).append("\" alt=\"")
                        .append(escape(item.productName())).append("\"></td>");
                }
                rows.append("<td valign=\"middle\" style=\"font-size:14px;line-height:1.5;overflow-wrap:anywhere;\">")
                    .append("<strong>").append(escape(item.productName())).append(" x ")
                    .append(item.quantity()).append("</strong>")
                    .append("<div style=\"font-size:12px;color:#696d69;\">")
                    .append(escape(item.sku())).append("</div>")
                    .append("<div>").append(money(item.unitPrice())).append(" / sản phẩm</div>")
                    .append("</td></tr></table></td></tr>");
            }
            return rows.toString();
        }
        // Older outbox entries without accessible order details retain their text summary.
        String summary = mail.itemSummary();
        StringBuilder rows = new StringBuilder();
        if (summary != null) {
            summary.lines().filter(line -> !line.isBlank()).forEach(line -> rows.append(
                    "<tr><td style=\"padding:13px 0;border-bottom:1px solid #eee;font-size:14px;line-height:1.5;overflow-wrap:anywhere;\">")
                    .append(escape(line)).append("</td></tr>"));
        }
        return rows.isEmpty() ? "<tr><td style=\"padding:13px 0;font-size:14px;\">Không có thông tin sản phẩm.</td></tr>"
                : rows.toString();
    }

    // Refer to public HTTPS images only; do not fetch URLs on the application server.
    private static String safeImageUrl(String raw) {
        if (raw == null || raw.isBlank() || raw.length() > 2048) return null;
        try {
            URI uri = URI.create(raw.strip());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getUserInfo() != null || uri.getFragment() != null
                    || uri.getPort() == 0 || uri.getPort() > 65535) return null;
            String ascii = uri.toASCIIString();
            return ascii.length() <= 2048 ? ascii : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String shippingDetails(EmailNotification mail) {
        return """
                <h2 style="font-size:16px;margin:26px 0 10px;">Thông tin vận chuyển</h2>
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="background:#f5f4ef;font-size:14px;line-height:1.5;">
                  <tr><td style="padding:16px;">
                    Đơn vị vận chuyển: <strong>%s</strong><br>
                    Mã vận đơn: <strong style="overflow-wrap:anywhere;word-break:break-all;">%s</strong>
                  </td></tr>
                </table>
                """.formatted(escape(mail.carrier()), escape(mail.trackingNumber()));
    }

    private static String money(BigDecimal amount) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        format.setMaximumFractionDigits(2);
        format.setMinimumFractionDigits(0);
        return format.format(amount) + " ₫";
    }

    private static String escape(String value) {
        if (value == null) return "—";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
