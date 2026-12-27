package com.fashionstore.service;

import com.fashionstore.exception.DataAccessException;
import com.fashionstore.exception.ValidationException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/** Các bước kiểm tra dùng chung cho service kho, đơn và vận chuyển. */
final class CommonValidation {
    private CommonValidation() {}

    /** Khóa chính trong hệ thống luôn lớn hơn 0. */
    static void id(long value, String field) {
        if (value <= 0) throw new ValidationException(field + " must be positive");
    }

    /** Chuỗi bắt buộc, trả về bản đã bỏ khoảng trắng hai đầu. */
    static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new ValidationException(field + " is required");
        return value.trim();
    }

    /** Chuỗi bắt buộc có giới hạn độ dài theo cột trong DB. */
    static String required(String value, String field, int max) {
        String clean = required(value, field);
        if (clean.length() > max) throw new ValidationException(field + " is too long");
        return clean;
    }

    /** Lý do ghi vào lịch sử: để trống thì dùng câu mặc định, dài quá thì cắt còn 500 ký tự. */
    static String reason(String value, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String clean = value.trim();
        return clean.substring(0, Math.min(500, clean.length()));
    }

    /** Số tiền không âm, tối đa hai chữ số thập phân. */
    static void money(BigDecimal value, String field) {
        if (value == null || value.signum() < 0 || value.scale() > 2)
            throw new ValidationException(field + " must be non-negative with at most 2 decimals");
    }

    /** Các hàm nhận Connection phải chạy trong giao dịch của bên gọi, nếu không sẽ không rollback được. */
    static void callerTransaction(Connection c, String operation) {
        try {
            if (c.getAutoCommit())
                throw new IllegalStateException(operation + " requires an existing caller-managed transaction");
        } catch (SQLException e) {
            throw new DataAccessException("Could not verify caller transaction", e);
        }
    }
}
