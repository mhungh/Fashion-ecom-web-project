// Gói exception biểu diễn các loại lỗi.
package com.fashionstore.exception;

// Trạng thái hiện tại không cho phép thao tác, ví dụ kho không đủ.
public class ConflictException extends BusinessException {
    // Truyền mã HTTP 409 và thông báo lên BusinessException.
    public ConflictException(String message) { super(409, message); }
}
