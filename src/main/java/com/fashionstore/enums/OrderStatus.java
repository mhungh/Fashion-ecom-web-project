// Gói enums giới hạn giá trị trạng thái và vai trò.
package com.fashionstore.enums;

// Các trạng thái của đơn hàng; quy tắc chuyển bước nằm trong Order.
public enum OrderStatus {
    // Theo thứ tự khai báo là chờ, xác nhận, xử lý, đã xuất, đã giao và đã hủy.
    PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED
}
