package com.fashionstore.dto;

import java.math.BigDecimal;

public class BagLine {
    private final StoreProduct product;
    private final StoreProduct.Variant variant;
    private final long image;
    private final int quantity;

    public BagLine(StoreProduct product, StoreProduct.Variant variant, long image, int quantity) {
        this.product = product;
        this.variant = variant;
        this.image = image;
        this.quantity = quantity;
    }

    public StoreProduct getProduct() { return product; }
    public StoreProduct.Variant getVariant() { return variant; }
    public long getImage() { return image; }
    public int getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return variant.getPrice().multiply(BigDecimal.valueOf(quantity)); }
}
