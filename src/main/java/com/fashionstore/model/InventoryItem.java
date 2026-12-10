package com.fashionstore.model;

import java.time.OffsetDateTime;

public record InventoryItem(long id, long inventoryId, long variantId, String sku,
                            int onHand, int reserved, OffsetDateTime updatedAt) {
    public int available() { return onHand - reserved; }
}
