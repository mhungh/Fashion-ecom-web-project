// Gói enums giới hạn giá trị trạng thái và vai trò.
package com.fashionstore.enums;

// Các trạng thái của đơn hàng; quy tắc chuyển bước nằm trong Order.
public enum OrderStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    PROCESSING("Đang chuẩn bị hàng"),
    SHIPPED("Đã gửi hàng"),
    DELIVERED("Đã giao hàng"),
    CANCELLED("Đã hủy");

    private final String label;

    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
