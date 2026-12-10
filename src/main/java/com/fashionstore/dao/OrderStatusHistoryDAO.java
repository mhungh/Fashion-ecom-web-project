package com.fashionstore.dao;

import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.OrderStatusHistory;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public final class OrderStatusHistoryDAO {
    public void append(Connection c, long orderId, OrderStatus from, OrderStatus to,
                       Long actorId, String reason) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO order_status_history(order_id,from_status,to_status,changed_by_staff_id,reason) " +
                        "VALUES(?,?,?,?,?)")) {
            ps.setLong(1, orderId);
            if (from == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, from.name());
            ps.setString(3, to.name());
            if (actorId == null) ps.setNull(4, Types.BIGINT); else ps.setLong(4, actorId);
            ps.setString(5, reason);
            if (ps.executeUpdate() != 1) throw new SQLException("History insert affected unexpected rows");
        }
    }

    public List<OrderStatusHistory> findByOrder(Connection c, long orderId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id,order_id,from_status,to_status,changed_by_staff_id,reason,changed_at " +
                        "FROM order_status_history WHERE order_id=? ORDER BY changed_at,id")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                List<OrderStatusHistory> result = new ArrayList<>();
                while (rs.next()) {
                    String from = rs.getString("from_status");
                    long actor = rs.getLong("changed_by_staff_id");
                    boolean actorNull = rs.wasNull();
                    result.add(new OrderStatusHistory(rs.getLong("id"), rs.getLong("order_id"),
                            from == null ? null : OrderStatus.valueOf(from),
                            OrderStatus.valueOf(rs.getString("to_status")),
                            actorNull ? null : actor, rs.getString("reason"),
                            rs.getObject("changed_at", OffsetDateTime.class)));
                }
                return result;
            }
        }
    }
}
