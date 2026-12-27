package com.fashionstore.dto;

import com.fashionstore.enums.OrderStatus;

/** Điều kiện lọc đơn ở trang quản trị. Trường null hoặc rỗng nghĩa là không lọc. */
public record OrderFilter(OrderStatus status, String keyword, Todo todo) {
    /** Việc đang chờ mà chỉ nhìn trạng thái đơn thì chưa đủ để biết. */
    public enum Todo { NO_SHIPMENT, COD_UNPAID }
}
