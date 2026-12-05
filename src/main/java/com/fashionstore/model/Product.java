package com.fashionstore.model;

/**
 * Thông tin chung của sản phẩm. Giá và SKU nằm ở {@link ProductVariant}.
 * active=true: hiện trên catalog/home/search; false: ẩn, đơn cũ vẫn hiển thị.
 */
public class Product {

    private long id;
    private long categoryId;
    private String name;
    private String description;
    private boolean active = true;

    public Product() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}