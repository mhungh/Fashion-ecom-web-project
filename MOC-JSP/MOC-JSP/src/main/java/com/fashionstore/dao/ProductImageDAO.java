package com.fashionstore.dao;

import com.fashionstore.model.ProductImage;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.time.OffsetDateTime;

public class ProductImageDAO {
    private ProductImage read(ResultSet rs) throws SQLException {
        ProductImage item = new ProductImage();
        item.setId(rs.getLong("id"));
        item.setProductId(rs.getLong("product_id"));
        item.setFilename(rs.getString("filename"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setPrimary(rs.getBoolean("is_primary"));
        item.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return item;
    }

    public ProductImage publicImage(Connection c, long id) throws SQLException {
        String sql = """
            SELECT i.* FROM product_images i
            JOIN products p ON p.id=i.product_id AND p.active
            JOIN categories k ON k.id=p.category_id AND k.active
            WHERE i.id=? AND EXISTS (
                SELECT 1 FROM product_variants v WHERE v.product_id=p.id AND v.active)
            """;
        try (PreparedStatement ps = Jdbc.prepare(c, sql, id); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new NoSuchElementException("Image not found");
            return read(rs);
        }
    }

    public ProductImage get(Connection c, long id) throws SQLException {
        String sql = "SELECT * FROM product_images WHERE id = ?";
        try (PreparedStatement ps = Jdbc.prepare(c, sql, id); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new NoSuchElementException("Resource not found");
            return read(rs);
        }
    }

    public List<ProductImage> list(Connection c, long productId) throws SQLException {
        String sql = "SELECT * FROM product_images WHERE product_id = ?"
                + " ORDER BY is_primary DESC, sort_order, id";
        List<ProductImage> items = new ArrayList<>();
        try (PreparedStatement ps = Jdbc.prepare(c, sql, productId); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) items.add(read(rs));
        }
        return items;
    }

    public long create(Connection c, long productId, String filename, int sortOrder, boolean primary) throws SQLException {
        String sql = "INSERT INTO product_images (product_id, filename, sort_order, is_primary)"
                + " VALUES (?, ?, ?, ?) RETURNING id";
        return Jdbc.insert(c, sql, productId, filename, sortOrder, primary);
    }

    public void update(Connection c, long id, int sortOrder) throws SQLException {
        String sql = "UPDATE product_images SET sort_order = ? WHERE id = ?";
        Jdbc.change(c, sql, sortOrder, id);
    }

    public void delete(Connection c, long id) throws SQLException {
        Jdbc.change(c, "DELETE FROM product_images WHERE id = ?", id);
    }

    public void makePrimary(Connection c, long productId, long id) throws SQLException {
        try (PreparedStatement ps = Jdbc.prepare(c,
                "UPDATE product_images SET is_primary = false WHERE product_id = ? AND is_primary", productId)) {
            ps.executeUpdate();
        }
        Jdbc.change(c, "UPDATE product_images SET is_primary = true WHERE product_id = ? AND id = ?", productId, id);
    }
}
