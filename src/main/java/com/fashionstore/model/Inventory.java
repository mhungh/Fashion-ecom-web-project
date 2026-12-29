// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng kiểu thời gian có độ lệch múi giờ.
import java.time.OffsetDateTime;
import java.util.List;

// Biểu diễn kho trung tâm và điều phối nghiệp vụ theo từng biến thể.
public final class Inventory {
    // Lưu khóa định danh của kho.
    private final long id;
    // Lưu tên kho.
    private final String name;
    // Lưu thời điểm tạo bản ghi.
    private final OffsetDateTime createdAt;
    // Khởi tạo danh sách rỗng để có thể duyệt ngay cả khi chưa nạp chi tiết.
    private List<InventoryItem> items = List.of();

    // Nhận các giá trị của kho trung tâm theo thứ tự tham số bên dưới.
    public Inventory(long id, String name, OffsetDateTime createdAt) {
        // Gán khóa định danh của kho.
        this.id = id;
        // Gán tên kho.
        this.name = name;
        // Gán thời điểm tạo bản ghi.
        this.createdAt = createdAt;
    }

    // Các getter cho JSP đọc thuộc tính bằng EL; mã Java cũng có thể gọi trực tiếp.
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
        // Sao chép danh sách để bên gọi không thể thêm hoặc xóa phần tử qua danh sách ban đầu.
        this.items = List.copyOf(items);
        // Đếm số mã biến thể khác nhau; nhiều dòng cùng biến thể chỉ được tính một lần.
        long uniqueVariants = this.items.stream().map(InventoryItem::variantId).distinct().count();
        // Nếu số mã nhỏ hơn số dòng thì kho chứa biến thể trùng.
        if (uniqueVariants != this.items.size()) throw new IllegalArgumentException("Mặt hàng bị trùng trong kho");
    }

    // Tra một biến thể trong danh sách tồn đã nạp vào kho.
    public InventoryItem findItem(long variantId) {
        // Lọc theo ID biến thể rồi lấy dòng đầu tiên khớp.
        return items.stream().filter(item -> item.variantId() == variantId).findFirst()
                // Báo lỗi nếu kho không có dòng tồn tương ứng.
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mặt hàng trong kho"));
    }

    // Trả số lượng còn bán được của riêng biến thể đã chọn.
    public int available(long variantId) { return findItem(variantId).available(); }
    // Giữ hàng của biến thể cho đơn, chưa trừ tồn thực tế.
    public void reserve(long variantId, int quantity) { findItem(variantId).reserve(quantity); }
    // Nhả số lượng đang giữ để biến thể có thể bán lại.
    public void release(long variantId, int quantity) { findItem(variantId).release(quantity); }
    // Nhập thêm hàng thực tế vào dòng tồn tương ứng.
    public void restock(long variantId, int quantity) { findItem(variantId).restock(quantity); }
    // Xuất lượng hàng đã giữ, giảm cả tồn thực tế lẫn lượng giữ.
    public void deduct(long variantId, int quantity) { findItem(variantId).deduct(quantity); }
    // Chuyển chênh lệch kiểm kê cho dòng tồn tự kiểm tra và cập nhật.
    public void adjustOnHand(long variantId, int delta) { findItem(variantId).adjustOnHand(delta); }
}
