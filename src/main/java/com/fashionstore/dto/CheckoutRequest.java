package com.fashionstore.dto;
import java.util.UUID;
public record CheckoutRequest(long addressId, String recipientName, String recipientPhone,
                              String couponCode, UUID requestKey, String reviewHash) {}
