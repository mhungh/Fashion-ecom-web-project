package com.fashionstore.model;

import java.math.BigDecimal;

public class CartItem {

    private ProductVariant product;
    private int quantity;
    private int availableQuantity;

    public int getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(int quantity) { availableQuantity = quantity; }

    public CartItem() {
    }

    public ProductVariant getProduct() {
        return product;
    }

    public void setProduct(ProductVariant product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }
        this.quantity = quantity;
    }

    public BigDecimal getLineTotal() {
        return product.getPrice()
                .multiply(BigDecimal.valueOf(quantity));
    }
}
