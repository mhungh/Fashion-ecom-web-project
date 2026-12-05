package com.fashionstore.model;

import java.math.BigDecimal;

/**
 * Biến thể bán được (SKU) của một sản phẩm: màu, size, giá.
 * Không lưu số lượng tồn; tồn nằm ở InventoryItem theo SKU.
 * active=true: mua được; false: không mua được nhưng vẫn hiện trong đơn cũ.
 */
public class ProductVariant {

    private long id;
    private long productId;
    private String sku;
    private String variantName;
    private String size;
    private String color;
    private BigDecimal price;
    private boolean active = true;

    public ProductVariant() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getVariantName() {
        return variantName;
    }

    public void setVariantName(String variantName) {
        this.variantName = variantName;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}