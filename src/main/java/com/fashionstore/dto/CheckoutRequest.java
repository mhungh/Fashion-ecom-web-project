package com.fashionstore.dto;

import java.util.UUID;
import com.fashionstore.enums.PaymentMethod;

public record CheckoutRequest(long addressId, String recipientName, String recipientPhone,
                              String couponCode, UUID requestKey, String reviewHash, PaymentMethod method) {
    public CheckoutRequest(long addressId, String name, String phone, String coupon, UUID key, String hash) {
        this(addressId, name, phone, coupon, key, hash, PaymentMethod.COD);
    }
}
