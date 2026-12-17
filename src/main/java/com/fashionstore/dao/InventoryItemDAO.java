package com.fashionstore.dao;

import com.fashionstore.model.InventoryItem;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public final class InventoryItemDAO {
    private static final String COLUMNS =
            "id, inventory_id, variant_id, sku, on_hand, reserved, updated_at";

    public List<InventoryItem> findAll(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT " + COLUMNS + " FROM inventory_items ORDER BY sku");
             ResultSet rs = ps.executeQuery()) {
            List<InventoryItem> result = new ArrayList<>();
            while (rs.next()) result.add(map(rs));
            return result;
        }
    }

    public InventoryItem findByVariant(Connection connection, long variantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT " + COLUMNS + " FROM inventory_items WHERE variant_id = ?")) {
            ps.setLong(1, variantId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public void create(Connection c, long variantId, String sku) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "INSERT INTO inventory_items(inventory_id,variant_id,sku,on_hand,reserved) VALUES (1,?,?,0,0)")) {
            s.setLong(1, variantId); s.setString(2, sku); s.executeUpdate();
        }
    }

    // Lock in the same order as product administration: parent, then variant.
    // A disabled variant cannot receive new reservations; existing reservations may still release/deduct.
    private boolean lockSellable(Connection c,long variantId) throws SQLException {
        try (PreparedStatement s=c.prepareStatement(
                "SELECT p.id FROM products p JOIN product_variants v ON v.product_id=p.id WHERE v.id=? AND p.active FOR SHARE OF p")) {
            s.setLong(1,variantId);
            try(ResultSet r=s.executeQuery()){if(!r.next())return false;}
        }
        try (PreparedStatement s=c.prepareStatement("SELECT id FROM product_variants WHERE id=? AND active FOR SHARE")) {
            s.setLong(1,variantId);
            try(ResultSet r=s.executeQuery()){return r.next();}
        }
    }

    public boolean reserve(Connection c, long variantId, int quantity) throws SQLException {
        if (quantity <= 0 || !lockSellable(c,variantId)) return false;
        return update(c, "UPDATE inventory_items SET reserved=reserved+?, updated_at=now() " +
                "WHERE variant_id=? AND on_hand-reserved>=?", quantity, variantId, quantity);
    }

    public boolean release(Connection c, long variantId, int quantity) throws SQLException {
        if (quantity <= 0) return false;
        return update(c, "UPDATE inventory_items SET reserved=reserved-?, updated_at=now() " +
                "WHERE variant_id=? AND reserved>=?", quantity, variantId, quantity);
    }

    public boolean deduct(Connection c, long variantId, int quantity) throws SQLException {
        if (quantity <= 0) return false;
        return update(c, "UPDATE inventory_items SET on_hand=on_hand-?, reserved=reserved-?, updated_at=now() " +
                "WHERE variant_id=? AND on_hand>=? AND reserved>=?", ps -> {
            ps.setInt(1, quantity); ps.setInt(2, quantity); ps.setLong(3, variantId);
            ps.setInt(4, quantity); ps.setInt(5, quantity);
        });
    }

    public boolean adjustOnHand(Connection c, long variantId, int delta) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE inventory_items SET on_hand=on_hand+?, updated_at=now() " +
                        "WHERE variant_id=? AND on_hand::bigint+? BETWEEN reserved AND 2147483647")) {
            ps.setInt(1, delta); ps.setLong(2, variantId); ps.setInt(3, delta);
            return ps.executeUpdate() == 1;
        }
    }

    private boolean update(Connection c, String sql, int quantity, long variantId, int condition)
            throws SQLException {
        return update(c, sql, ps -> {
            ps.setInt(1, quantity); ps.setLong(2, variantId); ps.setInt(3, condition);
        });
    }

    private boolean update(Connection c, String sql, Binder binder) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            return ps.executeUpdate() == 1;
        }
    }

    private InventoryItem map(ResultSet rs) throws SQLException {
        return new InventoryItem(rs.getLong("id"), rs.getLong("inventory_id"),
                rs.getLong("variant_id"), rs.getString("sku"), rs.getInt("on_hand"),
                rs.getInt("reserved"), rs.getObject("updated_at", OffsetDateTime.class));
    }

    @FunctionalInterface private interface Binder { void bind(PreparedStatement ps) throws SQLException; }
}
