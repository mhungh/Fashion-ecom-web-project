// Gói exception biểu diễn các loại lỗi.
package com.fashionstore.exception;

// Dữ liệu đầu vào không hợp lệ, ví dụ số lượng âm.
public class ValidationException extends BusinessException {
    // Truyền mã HTTP 400 và thông báo lên BusinessException.
    public ValidationException(String message) { super(400, message); }
}
