package com.fashionstore.dao;

import com.fashionstore.dto.ProductFilter;
import com.fashionstore.model.Product;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

public class ProductDAO {
    private Product read(ResultSet rs) throws SQLException {
        Product item = new Product();
        item.setId(rs.getLong("id"));
        item.setCategoryId(rs.getLong("category_id"));
        item.setName(rs.getString("name"));
        item.setDescription(rs.getString("description"));
        item.setActive(rs.getBoolean("active"));
        return item;
    }

    public Product get(Connection c, long id) throws SQLException {
        String sql = "SELECT * FROM products WHERE id = ?";
        try (PreparedStatement ps = Jdbc.prepare(c, sql, id); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new NoSuchElementException("Resource not found");
            return read(rs);
        }
    }

    public List<Product> list(Connection c) throws SQLException {
        String sql = "SELECT * FROM products"
                + " ORDER BY id";
        List<Product> items = new ArrayList<>();
        try (PreparedStatement ps = Jdbc.prepare(c, sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) items.add(read(rs));
        }
        return items;
    }

    public long create(Connection c, long categoryId, String name, String description) throws SQLException {
        String sql = "INSERT INTO products (category_id, name, description)"
                + " VALUES (?, ?, ?) RETURNING id";
        return Jdbc.insert(c, sql, categoryId, name, description);
    }

    public void update(Connection c, long id, String name, String description) throws SQLException {
        String sql = "UPDATE products SET name = ?, description = ? WHERE id = ?";
        Jdbc.change(c, sql, name, description, id);
    }

    public void setActive(Connection c, long id, boolean active) throws SQLException {
        Jdbc.change(c, "UPDATE products SET active = ? WHERE id = ?", active, id);
    }

    public void delete(Connection c, long id) throws SQLException {
        Jdbc.change(c, "DELETE FROM products WHERE id = ?", id);
    }

    public void lock(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = Jdbc.prepare(c, "SELECT id FROM products WHERE id = ? FOR UPDATE", id);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new NoSuchElementException("Product not found");
        }
    }

    public List<Product> search(Connection c, ProductFilter filter) throws SQLException {
        String sql = "SELECT p.* FROM products p JOIN categories k ON k.id = p.category_id"
                + " WHERE p.active AND k.active AND (? = 0 OR k.id = ?)"
                + " AND EXISTS (SELECT 1 FROM product_variants v WHERE v.product_id = p.id AND v.active"
                + " AND (strpos(lower(p.name), lower(?)) > 0 OR strpos(lower(p.description), lower(?)) > 0"
                + " OR strpos(lower(v.sku), lower(?)) > 0)"
                + " AND (? = '' OR lower(v.size) = lower(?)) AND (? = '' OR lower(v.color) = lower(?))"
                + " AND v.price BETWEEN COALESCE(CAST(? AS numeric), 0) AND COALESCE(CAST(? AS numeric), 9999999999.99))"
                + " ORDER BY p.id LIMIT 24 OFFSET ?";
        List<Product> items = new ArrayList<>();
        try (PreparedStatement ps = Jdbc.prepare(c, sql, filter.getCategoryId(), filter.getCategoryId(),
                filter.getQuery(), filter.getQuery(), filter.getQuery(), filter.getSize(), filter.getSize(),
                filter.getColor(), filter.getColor(), filter.getMinPrice(), filter.getMaxPrice(),
                (filter.getPage() - 1L) * 24);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) items.add(read(rs));
        }
        return items;
    }
}
