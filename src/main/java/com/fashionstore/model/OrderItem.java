package com.fashionstore.model;

import java.math.BigDecimal;

public record OrderItem(long id, long orderId, long variantId, String sku,
                        String productName, String color, String size,
                        BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}
