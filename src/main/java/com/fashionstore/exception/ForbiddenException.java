// Gói exception biểu diễn các loại lỗi.
package com.fashionstore.exception;

// Người gọi thiếu quyền thực hiện thao tác.
public class ForbiddenException extends BusinessException {
    // Truyền mã HTTP 403 và thông báo lên BusinessException.
    public ForbiddenException(String message) { super(403, message); }
}
