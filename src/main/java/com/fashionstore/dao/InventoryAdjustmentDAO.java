package com.fashionstore.dao;

import java.sql.*;
import java.util.UUID;

/** Ghi nhớ các yêu cầu điều chỉnh tồn đã xử lý. */
public final class InventoryAdjustmentDAO {
    /** Trả false khi requestId đã tồn tại. Hai yêu cầu cùng mã gửi đồng thời sẽ chờ nhau tại khóa chính. */
    public boolean insert(Connection c, UUID requestId, long variantId, int delta) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO inventory_adjustment_requests(request_id,variant_id,delta) VALUES (?,?,?) " +
                        "ON CONFLICT (request_id) DO NOTHING")) {
            ps.setObject(1, requestId); ps.setLong(2, variantId); ps.setInt(3, delta);
            return ps.executeUpdate() == 1;
        }
    }

    /** Kiểm tra lần gửi lại có đúng nội dung của lần đầu hay không. */
    public boolean matches(Connection c, UUID requestId, long variantId, int delta) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM inventory_adjustment_requests WHERE request_id=? AND variant_id=? AND delta=?")) {
            ps.setObject(1, requestId); ps.setLong(2, variantId); ps.setInt(3, delta);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
}
