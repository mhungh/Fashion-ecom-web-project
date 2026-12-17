package com.fashionstore.model;
import com.fashionstore.enums.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public record Payment(long id, PaymentMethod method, PaymentStatus status, BigDecimal amount,
                      String transactionReference, OffsetDateTime createdAt, OffsetDateTime updatedAt,
                      Long collectedByStaffId, OffsetDateTime collectedAt) {}
