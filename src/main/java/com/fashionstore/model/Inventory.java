// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng kiểu thời gian có độ lệch múi giờ.
import java.time.OffsetDateTime;
import java.util.List;

// Biểu diễn kho trung tâm và điều phối nghiệp vụ theo từng biến thể.
public final class Inventory {
    private final long id;
    private final String name;
    private final OffsetDateTime createdAt;
    private List<InventoryItem> items = List.of();

    // Nhận các giá trị của kho trung tâm theo thứ tự tham số bên dưới.
    public Inventory(long id, String name, OffsetDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }  // Đọc khóa chính của kho trung tâm.
    public long id() { return getId(); }  // Cách gọi ngắn của getId().

    public String getName() { return name; }  // Đọc tên kho.
    public String name() { return getName(); }  // Cách gọi ngắn của getName().

    public OffsetDateTime getCreatedAt() { return createdAt; }  // Đọc thời điểm tạo bản ghi.
    public OffsetDateTime createdAt() { return getCreatedAt(); }  // Cách gọi ngắn của getCreatedAt().

    // Jackson bỏ qua danh sách lồng này khi chuyển đối tượng sang JSON.
    @com.fasterxml.jackson.annotation.JsonIgnore
    public List<InventoryItem> getItems() { return items; }  // Đọc danh sách dòng tồn.
    // Sao chép danh sách để thay đổi ở danh sách gốc không tác động tới đây.
    public void setItems(List<InventoryItem> items) {
        this.items = List.copyOf(items);
        long uniqueVariants = this.items.stream().map(InventoryItem::variantId).distinct().count();
        if (uniqueVariants != this.items.size()) throw new IllegalArgumentException("Mặt hàng bị trùng trong kho");
    }

    public InventoryItem findItem(long variantId) {
        return items.stream().filter(item -> item.variantId() == variantId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mặt hàng trong kho"));
    }

    public int available(long variantId) { return findItem(variantId).available(); }
    public void reserve(long variantId, int quantity) { findItem(variantId).reserve(quantity); }
    public void release(long variantId, int quantity) { findItem(variantId).release(quantity); }
    public void restock(long variantId, int quantity) { findItem(variantId).restock(quantity); }
    public void deduct(long variantId, int quantity) { findItem(variantId).deduct(quantity); }
    public void adjustOnHand(long variantId, int delta) { findItem(variantId).adjustOnHand(delta); }
}
