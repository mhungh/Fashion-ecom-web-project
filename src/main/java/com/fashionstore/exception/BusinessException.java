// Gói exception biểu diễn các loại lỗi.
package com.fashionstore.exception;

// Lớp cha cho lỗi nghiệp vụ. Ngoại lệ runtime khiến giao dịch đang chạy hoàn tác.
public class BusinessException extends RuntimeException {
    // Mã phản hồi HTTP gắn với loại lỗi.
    private final int status;
    // Lưu thông báo ở lớp cha và mã HTTP ở đối tượng hiện tại.
    public BusinessException(int status, String message) { super(message); this.status = status; }
    // ErrorHandlingFilter đọc mã này khi trả lỗi cho trình duyệt.
    public int status() { return status; }
}
