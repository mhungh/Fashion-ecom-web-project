package com.fashionstore.model;

import java.time.OffsetDateTime;

/**
 * Metadata ảnh sản phẩm. DB chỉ lưu metadata URL HTTPS, không upload file trong MVP.
 * Mỗi Product có tối đa một ảnh primary (ràng buộc ở ProductService, trong transaction).
 */
public class ProductImage {

    private long id;
    private long productId;
    private String imageUrl;
    private boolean primary;
    private int sortOrder;
    private OffsetDateTime createdAt;

    public ProductImage() {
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

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public boolean isPrimary() {
        return primary;
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}