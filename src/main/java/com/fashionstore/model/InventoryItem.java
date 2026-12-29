// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng kiểu thời gian có độ lệch múi giờ.
import java.time.OffsetDateTime;
import java.util.Objects;

// Biểu diễn tồn thực tế, lượng giữ và các phép biến động hợp lệ của một biến thể.
public final class InventoryItem {
    // Lưu khóa định danh của dòng tồn.
    private final long id;
    // Lưu khóa kho chứa biến thể.
    private final long inventoryId;
    // Lưu khóa biến thể theo màu và cỡ.
    private final long variantId;
    // Lưu mã SKU để nhận diện biến thể.
    private final String sku;
    // Lưu số lượng thực có trong kho.
    private int onHand;
    // Lưu số lượng đã giữ cho các đơn chưa xuất.
    private int reserved;
    // Lưu thời điểm cập nhật gần nhất.
    private final OffsetDateTime updatedAt;

    // Tạo dòng tồn từ khóa kho, khóa biến thể và mã SKU.
    public InventoryItem(long id, long inventoryId, long variantId, String sku,
                            // Nhận thêm tồn thực tế, số đang giữ và thời điểm cập nhật.
                            int onHand, int reserved, OffsetDateTime updatedAt) {
        // Kiểm tra hai số lượng trước khi ghi vào đối tượng.
        validateStock(onHand, reserved);
        // Gán khóa định danh của dòng tồn.
        this.id = id;
        // Gán khóa kho chứa biến thể.
        this.inventoryId = inventoryId;
        // Gán khóa biến thể theo màu và cỡ.
        this.variantId = variantId;
        // Từ chối null trước khi gán mã SKU để nhận diện biến thể.
        this.sku = Objects.requireNonNull(sku, "sku");
        // Gán số lượng thực có trong kho.
        this.onHand = onHand;
        // Gán số lượng đã giữ cho các đơn chưa xuất.
        this.reserved = reserved;
        // Gán thời điểm cập nhật gần nhất.
        this.updatedAt = updatedAt;
    }

    // Các getter cho JSP đọc thuộc tính bằng EL; mã Java cũng có thể gọi trực tiếp.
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

    // Chỉ phần tồn thực tế chưa giữ cho đơn khác mới có thể bán.
    public int available() { return onHand - reserved; }
    public int getAvailable() { return available(); }  // Cho phép JSP đọc item.available và Jackson xuất trường available.

    // Đánh dấu một phần hàng còn bán được để dành cho đơn.
    public void reserve(int quantity) {
        // Yêu cầu số lượng dương để thao tác không bị đảo chiều.
        requirePositive(quantity);
        // Từ chối giữ thêm nếu phần tồn còn tự do không đủ.
        if (available() < quantity) throw new IllegalStateException("Không đủ hàng để bán");
        // Tăng lượng dành cho đơn; hàng vẫn nằm trong kho.
        reserved += quantity;
    }

    // Bỏ giữ hàng khi đơn chưa xuất kho.
    public void release(int quantity) {
        // Yêu cầu số lượng dương để thao tác không bị đảo chiều.
        requirePositive(quantity);
        // Chặn việc nhả nhiều hơn lượng đang giữ.
        if (reserved < quantity) throw new IllegalStateException("Số đang giữ không đủ để nhả");
        // Giảm lượng giữ để số còn bán được tăng tương ứng.
        reserved -= quantity;
    }

    // Ghi nhận hàng nhập thêm vào tồn thực tế.
    public void restock(int quantity) {
        // Yêu cầu số lượng dương để thao tác không bị đảo chiều.
        requirePositive(quantity);
        // Cộng bằng kiểu long để phát hiện tràn trước khi lưu về int.
        long updated = (long) onHand + quantity;
        // Từ chối nếu kết quả vượt giới hạn của trường tồn.
        if (updated > Integer.MAX_VALUE) throw new IllegalStateException("Số lượng tồn vượt mức cho phép");
        // Lưu tồn mới sau khi đã kiểm tra phạm vi.
        onHand = (int) updated;
    }

    // Áp dụng chênh lệch kiểm kê; giá trị âm là giảm tồn.
    public void adjustOnHand(int delta) {
        // Từ chối chênh lệch bằng không vì tồn sẽ không thay đổi.
        if (delta == 0) throw new IllegalArgumentException("Chênh lệch phải khác 0");
        // Tính tồn sau điều chỉnh bằng kiểu long để tránh tràn khi cộng.
        long updated = (long) onHand + delta;
        // So tồn mới với lượng đã giữ và giới hạn lưu trữ.
        if (updated < reserved || updated > Integer.MAX_VALUE)
            // Dừng trước khi ghi một số tồn không hợp lệ.
            throw new IllegalStateException("Tồn mới thấp hơn số đang giữ hoặc vượt mức cho phép");
        // Lưu tồn mới sau khi đã kiểm tra phạm vi.
        onHand = (int) updated;
    }

    // Xuất kho số hàng đã dành cho đơn.
    public void deduct(int quantity) {
        // Yêu cầu số lượng dương để thao tác không bị đảo chiều.
        requirePositive(quantity);
        // Kiểm tra cả lượng đã giữ lẫn lượng thực tế trước khi trừ.
        if (reserved < quantity || onHand < quantity)
            // Báo lỗi nếu không thể xuất đủ số lượng yêu cầu.
            throw new IllegalStateException("Số đang giữ không đủ để xuất kho");
        // Trừ số hàng vừa rời kho.
        onHand -= quantity;
        // Giải phóng phần giữ tương ứng với hàng đã xuất.
        reserved -= quantity;
    }

    // Gom quy tắc số lượng dương cho các thao tác nhập, giữ, nhả và xuất.
    private static void requirePositive(int quantity) {
        // Từ chối số không và số âm ngay ở đầu thao tác.
        if (quantity <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
    }

    // Kiểm tra quan hệ giữa tồn thực tế và phần đã giữ.
    private static void validateStock(int onHand, int reserved) {
        // Phát hiện số âm hoặc lượng giữ vượt quá hàng thực có.
        if (onHand < 0 || reserved < 0 || reserved > onHand)
            // Báo dữ liệu đầu vào sai để không tạo dòng tồn mâu thuẫn.
            throw new IllegalArgumentException("Stock must satisfy 0 <= reserved <= onHand");
    }
}
