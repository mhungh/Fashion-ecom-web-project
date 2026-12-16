package com.fashionstore.model;

import java.time.OffsetDateTime;

public class Inventory {
    private long id;
    private String name;
    private OffsetDateTime createdAt;
    private java.util.List<InventoryItem> items = java.util.List.of();

    public Inventory() {}

    public Inventory(long id, String name, OffsetDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long id() { return getId(); }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String name() { return getName(); }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime createdAt() { return getCreatedAt(); }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public java.util.List<InventoryItem> getItems() { return items; }
    public void setItems(java.util.List<InventoryItem> items) { this.items = java.util.List.copyOf(items); }
}
