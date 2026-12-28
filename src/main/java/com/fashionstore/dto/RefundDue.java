package com.fashionstore.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Đơn đã hủy nhưng đã thu tiền, đang chờ hoàn cho khách. */
public record RefundDue(long orderId, String orderNumber, String recipientName, String recipientPhone,
                        BigDecimal amount, String transactionNo, OffsetDateTime paidAt) {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    public long getOrderId() { return orderId; }
    public String getOrderNumber() { return orderNumber; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public BigDecimal getAmount() { return amount; }
    public String getTransactionNo() { return transactionNo; }
    public String getPaidAtDisplay() { return paidAt == null ? "" : TIME.format(paidAt); }
}
