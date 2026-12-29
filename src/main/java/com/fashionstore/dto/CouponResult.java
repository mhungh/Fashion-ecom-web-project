package com.fashionstore.dto;
import java.math.BigDecimal;
public record CouponResult(Long couponId, String code, BigDecimal discount) {
    public String getCode() { return code; }
    public BigDecimal getDiscount() { return discount; }
}
