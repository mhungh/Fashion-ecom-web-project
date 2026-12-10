package com.fashionstore.dao;

import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.model.Shipment;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public final class ShipmentDAO {
    private static final String COLUMNS =
            "id,order_id,carrier,tracking_number,status,shipped_at,delivered_at,updated_at";

    public long insert(Connection c, long orderId, String carrier, String tracking) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO shipments(order_id,carrier,tracking_number,status) VALUES(?,?,?,'PENDING') RETURNING id")) {
            ps.setLong(1, orderId); ps.setString(2, carrier); ps.setString(3, tracking);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }

    public Shipment findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM shipments WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public Shipment findByOrder(Connection c, long orderId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM shipments WHERE order_id=?")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public List<Shipment> findRecent(Connection c, int limit) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUMNS + " FROM shipments ORDER BY updated_at DESC,id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Shipment> result = new ArrayList<>();
                while (rs.next()) result.add(map(rs));
                return result;
            }
        }
    }

    public boolean transition(Connection c, long id, ShipmentStatus from, ShipmentStatus to) throws SQLException {
        String times = to == ShipmentStatus.SHIPPED ? ", shipped_at=COALESCE(shipped_at,now())"
                : to == ShipmentStatus.DELIVERED ? ", delivered_at=now()" : "";
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE shipments SET status=?,updated_at=now()" + times + " WHERE id=? AND status=?")) {
            ps.setString(1, to.name()); ps.setLong(2, id); ps.setString(3, from.name());
            return ps.executeUpdate() == 1;
        }
    }

    private Shipment map(ResultSet rs) throws SQLException {
        return new Shipment(rs.getLong("id"), rs.getLong("order_id"), rs.getString("carrier"),
                rs.getString("tracking_number"), ShipmentStatus.valueOf(rs.getString("status")),
                rs.getObject("shipped_at", OffsetDateTime.class),
                rs.getObject("delivered_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class));
    }
}
