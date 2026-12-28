// Gói enums giới hạn giá trị trạng thái và vai trò.
package com.fashionstore.enums;

// Trạng thái riêng của vận đơn; khi giao thất bại đơn vẫn ở SHIPPED.
public enum ShipmentStatus {
    // Chờ xuất, đã xuất, đang giao, đã giao, giao thất bại hoặc đã hủy.
    PENDING("Chờ gửi hàng"), SHIPPED("Đã xuất kho"), IN_TRANSIT("Đang vận chuyển"),
    DELIVERED("Đã giao hàng"), FAILED("Giao thất bại"), CANCELLED("Đã hủy");

    private final String label;
    ShipmentStatus(String label) { this.label = label; }
    public String getLabel() { return label; }

    public String getName() { return name(); }
}
