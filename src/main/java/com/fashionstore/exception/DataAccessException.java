// Gói exception biểu diễn các loại lỗi.
package com.fashionstore.exception;

// Báo lỗi hạ tầng như kết nối hoặc truy vấn SQL thất bại.
public class DataAccessException extends RuntimeException {
    // Giữ nguyên ngoại lệ gốc để máy chủ ghi log và tìm nguyên nhân.
    public DataAccessException(String message, Throwable cause) { super(message, cause); }
}
