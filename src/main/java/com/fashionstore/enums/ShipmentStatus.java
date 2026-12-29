// Gói enums giới hạn giá trị trạng thái và vai trò.
package com.fashionstore.enums;

// Trạng thái riêng của vận đơn; khi giao thất bại đơn vẫn ở SHIPPED.
public enum ShipmentStatus {
    // Chờ xuất, đã xuất, đang giao, đã giao, giao thất bại hoặc đã hủy.
    PENDING("Chờ gửi hàng"), SHIPPED("Đã xuất kho"), IN_TRANSIT("Đang vận chuyển"),
    // Phân biệt giao thành công, giao thất bại có thể giao lại và vận đơn đã hủy.
    DELIVERED("Đã giao hàng"), FAILED("Giao thất bại"), CANCELLED("Đã hủy");

    // Lưu nhãn tiếng Việt dùng để hiển thị.
    private final String label;
    // Gắn nhãn hiển thị với từng mã trạng thái vận đơn.
    ShipmentStatus(String label) { this.label = label; }
    // JSP đọc nhãn tiếng Việt để hiển thị cho người dùng.
    public String getLabel() { return label; }

    // Cung cấp tên hằng cho EL khi cần so sánh với mã gửi từ biểu mẫu.
    public String getName() { return name(); }
}
