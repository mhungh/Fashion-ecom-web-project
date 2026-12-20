package com.fashionstore.dao;

import com.fashionstore.model.ProductVariant;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.math.BigDecimal;

public class ProductVariantDAO {
    private ProductVariant read(ResultSet rs) throws SQLException {
        ProductVariant item = new ProductVariant();
        item.setId(rs.getLong("id"));
        item.setProductId(rs.getLong("product_id"));
        item.setSku(rs.getString("sku"));
        item.setSize(rs.getString("size"));
        item.setColor(rs.getString("color"));
        item.setPrice(rs.getBigDecimal("price"));
        item.setActive(rs.getBoolean("active"));
        return item;
    }

    public ProductVariant get(Connection c, long id) throws SQLException {
        String sql = "SELECT * FROM product_variants WHERE id = ?";
        try (PreparedStatement ps = Jdbc.prepare(c, sql, id); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new NoSuchElementException("Resource not found");
            return read(rs);
        }
    }

    public List<ProductVariant> list(Connection c, long productId, boolean activeOnly) throws SQLException {
        String sql = "SELECT * FROM product_variants WHERE product_id = ?" + (activeOnly ? " AND active" : "")
                + " ORDER BY id";
        List<ProductVariant> items = new ArrayList<>();
        try (PreparedStatement ps = Jdbc.prepare(c, sql, productId); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) items.add(read(rs));
        }
        return items;
    }

    public long create(Connection c, long productId, String sku, String size, String color, BigDecimal price) throws SQLException {
        String sql = "INSERT INTO product_variants (product_id, sku, size, color, price)"
                + " VALUES (?, ?, ?, ?, ?) RETURNING id";
        return Jdbc.insert(c, sql, productId, sku, size, color, price);
    }

    public void update(Connection c, long id, String sku, String size, String color, BigDecimal price) throws SQLException {
        String sql = "UPDATE product_variants SET sku = ?, size = ?, color = ?, price = ? WHERE id = ?";
        Jdbc.change(c, sql, sku, size, color, price, id);
    }

    public void setActive(Connection c, long id, boolean active) throws SQLException {
        Jdbc.change(c, "UPDATE product_variants SET active = ? WHERE id = ?", active, id);
    }

    public void delete(Connection c, long id) throws SQLException {
        Jdbc.change(c, "DELETE FROM product_variants WHERE id = ?", id);
    }

    public void lock(Connection c, long id) throws SQLException {
        String sql = "SELECT id FROM product_variants WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = Jdbc.prepare(c, sql, id); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new NoSuchElementException("Variant not found");
        }
    }
}
