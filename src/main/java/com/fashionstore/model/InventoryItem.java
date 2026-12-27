// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng kiểu thời gian có độ lệch múi giờ.
import java.time.OffsetDateTime;
import java.util.Objects;

// Biểu diễn tồn thực tế, lượng giữ và các phép biến động hợp lệ của một biến thể.
public final class InventoryItem {
    private final long id;
    private final long inventoryId;
    private final long variantId;
    private final String sku;
    private int onHand;
    private int reserved;
    private final OffsetDateTime updatedAt;

    public InventoryItem(long id, long inventoryId, long variantId, String sku,
                            int onHand, int reserved, OffsetDateTime updatedAt) {
        validateStock(onHand, reserved);
        this.id = id;
        this.inventoryId = inventoryId;
        this.variantId = variantId;
        this.sku = Objects.requireNonNull(sku, "sku");
        this.onHand = onHand;
        this.reserved = reserved;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }  // Đọc khóa chính của dòng tồn của một biến thể.
    public long id() { return getId(); }  // Cách gọi ngắn của getId().

    public long getInventoryId() { return inventoryId; }  // Đọc ID kho chứa biến thể.
    public long inventoryId() { return getInventoryId(); }  // Cách gọi ngắn của getInventoryId().

    public long getVariantId() { return variantId; }  // Đọc ID biến thể tương ứng màu và cỡ.
    public long variantId() { return getVariantId(); }  // Cách gọi ngắn của getVariantId().

    public String getSku() { return sku; }  // Đọc mã SKU của biến thể.
    public String sku() { return getSku(); }  // Cách gọi ngắn của getSku().

    public int getOnHand() { return onHand; }  // Đọc số lượng thực tế trong kho.
    public int onHand() { return getOnHand(); }  // Cách gọi ngắn của getOnHand().

    public int getReserved() { return reserved; }  // Đọc số lượng đã giữ cho các đơn chưa xuất.
    public int reserved() { return getReserved(); }  // Cách gọi ngắn của getReserved().

    public OffsetDateTime getUpdatedAt() { return updatedAt; }  // Đọc thời điểm cập nhật gần nhất.
    public OffsetDateTime updatedAt() { return getUpdatedAt(); }  // Cách gọi ngắn của getUpdatedAt().

    public int available() { return onHand - reserved; }
    public int getAvailable() { return available(); }  // Cho phép JSP đọc item.available và Jackson xuất trường available.

    public void reserve(int quantity) {
        requirePositive(quantity);
        if (available() < quantity) throw new IllegalStateException("Insufficient available stock");
        reserved += quantity;
    }

    public void release(int quantity) {
        requirePositive(quantity);
        if (reserved < quantity) throw new IllegalStateException("Reserved stock is insufficient");
        reserved -= quantity;
    }

    public void restock(int quantity) {
        requirePositive(quantity);
        long updated = (long) onHand + quantity;
        if (updated > Integer.MAX_VALUE) throw new IllegalStateException("Stock quantity exceeds the supported range");
        onHand = (int) updated;
    }

    public void adjustOnHand(int delta) {
        if (delta == 0) throw new IllegalArgumentException("delta must not be zero");
        long updated = (long) onHand + delta;
        if (updated < reserved || updated > Integer.MAX_VALUE)
            throw new IllegalStateException("Adjustment would violate reserved stock or quantity limits");
        onHand = (int) updated;
    }

    public void deduct(int quantity) {
        requirePositive(quantity);
        if (reserved < quantity || onHand < quantity)
            throw new IllegalStateException("Insufficient reserved stock to deduct");
        onHand -= quantity;
        reserved -= quantity;
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
    }

    private static void validateStock(int onHand, int reserved) {
        if (onHand < 0 || reserved < 0 || reserved > onHand)
            throw new IllegalArgumentException("Stock must satisfy 0 <= reserved <= onHand");
    }
}
