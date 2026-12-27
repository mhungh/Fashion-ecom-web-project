// Gói enums giới hạn giá trị trạng thái và vai trò.
package com.fashionstore.enums;

// Trạng thái riêng của vận đơn; khi giao thất bại đơn vẫn ở SHIPPED.
public enum ShipmentStatus {
    // Chờ xuất, đã xuất, đang giao, đã giao, giao thất bại hoặc đã hủy.
    PENDING, SHIPPED, IN_TRANSIT, DELIVERED, FAILED, CANCELLED
}
