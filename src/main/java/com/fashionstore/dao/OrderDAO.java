package com.fashionstore.dao;

import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.Order;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public final class OrderDAO {
    private static final String COLUMNS = "id, order_number, customer_id, payment_id, status, " +
            "subtotal, discount, shipping_fee, total, recipient_name, recipient_phone, " +
            "shipping_address, created_at, updated_at";

    public long insert(Connection c, Order order) throws SQLException {
        String sql = "INSERT INTO orders(order_number,customer_id,payment_id,status,subtotal,discount," +
                "shipping_fee,total,recipient_name,recipient_phone,shipping_address) " +
                "VALUES(?,?,?,?,?,?,?,?,?,?,?) RETURNING id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, order.orderNumber()); ps.setLong(2, order.customerId());
            if (order.paymentId() == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, order.paymentId());
            ps.setString(4, order.status().name()); ps.setBigDecimal(5, order.subtotal());
            ps.setBigDecimal(6, order.discount()); ps.setBigDecimal(7, order.shippingFee());
            ps.setBigDecimal(8, order.total()); ps.setString(9, order.recipientName());
            ps.setString(10, order.recipientPhone()); ps.setString(11, order.shippingAddress());
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }

    public Order findById(Connection c, long id) throws SQLException {
        return find(c, id, false);
    }

    public Order findByIdForUpdate(Connection c, long id) throws SQLException {
        return find(c, id, true);
    }

    private Order find(Connection c, long id, boolean lock) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM orders WHERE id=?" + (lock ? " FOR UPDATE" : "");
        // PostgreSQL row lock serializes cancellation, shipment creation and dispatch.
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public List<Order> findRecent(Connection c, int limit) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUMNS + " FROM orders ORDER BY created_at DESC, id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Order> result = new ArrayList<>();
                while (rs.next()) result.add(map(rs));
                return result;
            }
        }
    }

    public boolean transition(Connection c, long id, OrderStatus from, OrderStatus to) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE orders SET status=?, updated_at=now() WHERE id=? AND status=?")) {
            ps.setString(1, to.name()); ps.setLong(2, id); ps.setString(3, from.name());
            return ps.executeUpdate() == 1;
        }
    }

    private Order map(ResultSet rs) throws SQLException {
        long payment = rs.getLong("payment_id");
        Long paymentId = rs.wasNull() ? null : payment;
        return new Order(rs.getLong("id"), rs.getString("order_number"), rs.getLong("customer_id"),
                paymentId, OrderStatus.valueOf(rs.getString("status")), rs.getBigDecimal("subtotal"),
                rs.getBigDecimal("discount"), rs.getBigDecimal("shipping_fee"), rs.getBigDecimal("total"),
                rs.getString("recipient_name"), rs.getString("recipient_phone"),
                rs.getString("shipping_address"), rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class));
    }
}
