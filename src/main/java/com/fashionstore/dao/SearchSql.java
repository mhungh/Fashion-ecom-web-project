package com.fashionstore.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Ghép điều kiện WHERE cho các trang tìm kiếm. Giá trị luôn đi qua dấu ?, không nối vào câu SQL. */
final class SearchSql {
    private final StringBuilder where = new StringBuilder(" WHERE true");
    private final List<Object> values = new ArrayList<>();

    SearchSql and(String condition, Object... params) {
        where.append(" AND (").append(condition).append(')');
        values.addAll(List.of(params));
        return this;
    }

    /** Từ khóa toàn chữ số thì so khớp đúng ID, vì tìm "8" trong mã dài sẽ ra gần như mọi dòng. */
    static Long asId(String keyword) {
        String digits = keyword.startsWith("#") ? keyword.substring(1) : keyword;
        return digits.matches("[0-9]{1,18}") ? Long.valueOf(digits) : null;
    }

    String where() { return where.toString(); }

    /** Gắn tham số của WHERE rồi tới LIMIT, OFFSET nếu có. */
    void bind(PreparedStatement ps, Object... tail) throws SQLException {
        int index = 1;
        for (Object value : values) ps.setObject(index++, value);
        for (Object value : tail) ps.setObject(index++, value);
    }

    long count(Connection c, String table) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM " + table + where)) {
            bind(ps);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }
}
