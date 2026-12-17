package com.fashionstore.model;
import com.fashionstore.enums.CouponType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public record Coupon(long id, String code, CouponType type, BigDecimal value,
                     BigDecimal minOrderAmount, BigDecimal maxDiscount, OffsetDateTime startsAt,
                     OffsetDateTime endsAt, Integer usageLimit, boolean active) {}
