// Gói enums giới hạn giá trị trạng thái và vai trò.
package com.fashionstore.enums;

// Các trạng thái của đơn hàng; quy tắc chuyển bước nằm trong Order.
public enum OrderStatus {
    // Đơn vừa được tạo và đang chờ nhân viên xác nhận.
    PENDING("Chờ xác nhận"),
    // Nhân viên đã nhận xử lý đơn.
    CONFIRMED("Đã xác nhận"),
    // Kho đang chuẩn bị hàng trước khi gửi.
    PROCESSING("Đang chuẩn bị hàng"),
    // Hàng đã được xuất để giao cho khách.
    SHIPPED("Đã gửi hàng"),
    // Khách đã nhận hàng, kết thúc luồng giao thành công.
    DELIVERED("Đã giao hàng"),
    // Đơn dừng ở trạng thái hủy.
    CANCELLED("Đã hủy");

    // Lưu nhãn tiếng Việt dùng để hiển thị.
    private final String label;

    // Gắn nhãn tiếng Việt cho từng hằng khi enum được khởi tạo.
    OrderStatus(String label) { this.label = label; }
    // Cho phép JSP đọc nhãn qua thuộc tính label.
    public String getLabel() { return label; }
}
