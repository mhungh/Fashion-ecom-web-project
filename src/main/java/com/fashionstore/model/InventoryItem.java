package com.fashionstore.model;

import java.time.OffsetDateTime;

public class InventoryItem {
    private long id;
    private long inventoryId;
    private long variantId;
    private String sku;
    private int onHand;
    private int reserved;
    private OffsetDateTime updatedAt;

    public InventoryItem() {}

    public InventoryItem(long id, long inventoryId, long variantId, String sku,
                            int onHand, int reserved, OffsetDateTime updatedAt) {
        this.id = id;
        this.inventoryId = inventoryId;
        this.variantId = variantId;
        this.sku = sku;
        this.onHand = onHand;
        this.reserved = reserved;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long id() { return getId(); }

    public long getInventoryId() { return inventoryId; }
    public void setInventoryId(long inventoryId) { this.inventoryId = inventoryId; }
    public long inventoryId() { return getInventoryId(); }

    public long getVariantId() { return variantId; }
    public void setVariantId(long variantId) { this.variantId = variantId; }
    public long variantId() { return getVariantId(); }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String sku() { return getSku(); }

    public int getOnHand() { return onHand; }
    public void setOnHand(int onHand) { this.onHand = onHand; }
    public int onHand() { return getOnHand(); }

    public int getReserved() { return reserved; }
    public void setReserved(int reserved) { this.reserved = reserved; }
    public int reserved() { return getReserved(); }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public OffsetDateTime updatedAt() { return getUpdatedAt(); }

    public int available() { return onHand - reserved; }
    public int getAvailable() { return available(); }
}
