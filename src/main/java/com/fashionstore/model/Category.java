package com.fashionstore.model;

/**
 * Danh mục thời trang. Không xóa cứng; khi active=false chỉ ẩn khỏi menu,
 * sản phẩm bên trong không tự ẩn.
 */
public class Category {

    private long id;
    private String name;
    private boolean active = true;

    public Category() {
    }

    public Category(long id, String name, boolean active) {
        this.id = id;
        this.name = name;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}