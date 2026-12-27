package com.fashionstore.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class Cart {

    private long id;
    private long customerId;
    private OffsetDateTime updatedAt;
    private List<CartItem> items;

    public Cart() {
        items = new ArrayList<>();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(long customerId) {
        this.customerId = customerId;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public void setItems(List<CartItem> items) {
        this.items = new ArrayList<>(items);
    }

    public void addItem(ProductVariant product, int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng không hợp lệ");
        }

        for (CartItem item : items) {
            if (item.getProduct().getId() == product.getId()) {
                item.setQuantity(
                        Math.addExact(item.getQuantity(), quantity));
                updatedAt = OffsetDateTime.now();
                return;
            }
        }

        CartItem item = new CartItem();
        item.setProduct(product);
        item.setQuantity(quantity);

        items.add(item);
        updatedAt = OffsetDateTime.now();
    }

    public void removeItem(ProductVariant product) {

        if (items.removeIf(item ->
                item.getProduct().getId() == product.getId())) {
            updatedAt = OffsetDateTime.now();
        }
    }

    public void updateQuantity(ProductVariant product, int quantity) {

        if (quantity < 0) {
            throw new IllegalArgumentException("Số lượng không hợp lệ");
        }

        if (quantity == 0) {
            removeItem(product);
            return;
        }

        for (CartItem item : items) {
            if (item.getProduct().getId() == product.getId()) {
                item.setQuantity(quantity);
                updatedAt = OffsetDateTime.now();
                return;
            }
        }
    }

    public BigDecimal calculateSubtotal() {

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem item : items) {
            subtotal = subtotal.add(item.getLineTotal());
        }

        return subtotal;
    }
}
