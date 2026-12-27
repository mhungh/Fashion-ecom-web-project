// Gói exception biểu diễn các loại lỗi.
package com.fashionstore.exception;

// Không tìm thấy tài nguyên theo ID, ví dụ đơn đã tra cứu.
public class NotFoundException extends BusinessException {
    // Truyền mã HTTP 404 và thông báo lên BusinessException.
    public NotFoundException(String message) { super(404, message); }
}
