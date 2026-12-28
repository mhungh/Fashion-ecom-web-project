package com.fashionstore.dao;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Ghi nhớ các yêu cầu điều chỉnh tồn đã xử lý. */
public final class InventoryAdjustmentDAO {
    /** Trả false khi requestId đã tồn tại. Hai yêu cầu cùng mã gửi đồng thời sẽ chờ nhau tại khóa chính. */
    public boolean insert(Connection c, UUID requestId, long variantId, int delta, Long staffId, String reason) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO inventory_adjustment_requests(request_id,variant_id,delta,staff_id,reason) VALUES (?,?,?,?,?) " +
                        "ON CONFLICT (request_id) DO NOTHING")) {
            ps.setObject(1, requestId); ps.setLong(2, variantId); ps.setInt(3, delta);
            ps.setObject(4, staffId, Types.BIGINT); ps.setString(5, reason);
            return ps.executeUpdate() == 1;
        }
    }

    /** Kiểm tra lần gửi lại có đúng nội dung của lần đầu hay không. */
    public boolean matches(Connection c, UUID requestId, long variantId, int delta, Long staffId, String reason) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM inventory_adjustment_requests WHERE request_id=? AND variant_id=? AND delta=? " +
                        "AND staff_id IS NOT DISTINCT FROM ? AND reason IS NOT DISTINCT FROM ?")) {
            ps.setObject(1, requestId); ps.setLong(2, variantId); ps.setInt(3, delta);
            ps.setObject(4, staffId, Types.BIGINT); ps.setString(5, reason);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Một lần điều chỉnh đã ghi nhận. staff và reason là null với dữ liệu cũ trước V012. */
    public record Entry(OffsetDateTime createdAt, String sku, int delta, String staff, String reason) {
        private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

        @JsonIgnore
        public String getCreatedAtDisplay() {
            return createdAt == null ? "" : DISPLAY_TIME.format(createdAt);
        }

        public String getSku() { return sku; }
        public int getDelta() { return delta; }
        public String getStaff() { return staff; }
        public String getReason() { return reason; }
    }

    /** Các lần điều chỉnh gần nhất, mới trước. */
    public List<Entry> recent(Connection c, int limit) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT a.created_at, v.sku, a.delta, u.email, a.reason
                FROM inventory_adjustment_requests a
                JOIN product_variants v ON v.id=a.variant_id
                LEFT JOIN users u ON u.id=a.staff_id
                ORDER BY a.created_at DESC, a.request_id LIMIT ?
                """)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Entry> result = new ArrayList<>();
                while (rs.next()) result.add(new Entry(rs.getObject(1, OffsetDateTime.class), rs.getString(2),
                        rs.getInt(3), rs.getString(4), rs.getString(5)));
                return result;
            }
        }
    }
}
