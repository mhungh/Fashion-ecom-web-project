package com.fashionstore.model;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import com.fashionstore.enums.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public record Payment(long id, PaymentMethod method, PaymentStatus status, BigDecimal amount,
                      String transactionReference, OffsetDateTime createdAt, OffsetDateTime updatedAt,
                      Long collectedByStaffId, OffsetDateTime collectedAt) {
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    @JsonIgnore
    public String getCollectedAtDisplay() {
        return collectedAt == null ? "" : DISPLAY_TIME.format(collectedAt);
    }

    public PaymentMethod getMethod() { return method; }
    public PaymentStatus getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public String getTransactionReference() { return transactionReference; }
    public Long getCollectedByStaffId() { return collectedByStaffId; }
}
