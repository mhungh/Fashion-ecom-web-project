package com.fashionstore.model;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import com.fashionstore.enums.CouponType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public record Coupon(long id, String code, CouponType type, BigDecimal value,
                     BigDecimal minOrderAmount, BigDecimal maxDiscount, OffsetDateTime startsAt,
                     OffsetDateTime endsAt, Integer usageLimit, boolean active) {
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    private static final DateTimeFormatter INPUT_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    @JsonIgnore
    public String getStartsAtDisplay() {
        return startsAt == null ? "" : DISPLAY_TIME.format(startsAt);
    }

    @JsonIgnore
    public String getStartsAtInput() {
        return startsAt == null ? "" : INPUT_TIME.format(startsAt);
    }

    @JsonIgnore
    public String getEndsAtDisplay() {
        return endsAt == null ? "" : DISPLAY_TIME.format(endsAt);
    }

    @JsonIgnore
    public String getEndsAtInput() {
        return endsAt == null ? "" : INPUT_TIME.format(endsAt);
    }

    public long getId() { return id; }
    public String getCode() { return code; }
    public CouponType getType() { return type; }
    public BigDecimal getValue() { return value; }
    public BigDecimal getMinOrderAmount() { return minOrderAmount; }
    public BigDecimal getMaxDiscount() { return maxDiscount; }
    public Integer getUsageLimit() { return usageLimit; }
    public boolean isActive() { return active; }
}
