// Đặt đối tượng truyền điều kiện tìm kiếm vào gói DTO.
package com.fashionstore.dto;

// Dùng enum để giới hạn bộ lọc vào các trạng thái đơn hợp lệ.
import com.fashionstore.enums.OrderStatus;

/** Điều kiện lọc đơn ở trang quản trị. Trường null hoặc rỗng nghĩa là không lọc. */
public record OrderFilter(OrderStatus status, String keyword, Todo todo) {
    /** Việc đang chờ mà chỉ nhìn trạng thái đơn thì chưa đủ để biết. */
    // Phân biệt đơn chờ tạo vận đơn và đơn đã giao nhưng còn chờ thu COD.
    public enum Todo { NO_SHIPMENT, COD_UNPAID }
}
