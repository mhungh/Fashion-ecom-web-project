package com.fashionstore.dao;

import com.fashionstore.model.Category;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

public class CategoryDAO {
    private Category read(ResultSet rs) throws SQLException {
        Category item = new Category();
        item.setId(rs.getLong("id"));
        item.setName(rs.getString("name"));
        item.setActive(rs.getBoolean("active"));
        return item;
    }

    public Category get(Connection c, long id) throws SQLException {
        String sql = "SELECT * FROM categories WHERE id = ?";
        try (PreparedStatement ps = Jdbc.prepare(c, sql, id); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new NoSuchElementException("Resource not found");
            return read(rs);
        }
    }

    public List<Category> list(Connection c) throws SQLException {
        String sql = "SELECT * FROM categories"
                + " ORDER BY id";
        List<Category> items = new ArrayList<>();
        try (PreparedStatement ps = Jdbc.prepare(c, sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) items.add(read(rs));
        }
        return items;
    }

    public long create(Connection c, String name) throws SQLException {
        String sql = "INSERT INTO categories (name)"
                + " VALUES (?) RETURNING id";
        return Jdbc.insert(c, sql, name);
    }

    public void update(Connection c, long id, String name) throws SQLException {
        String sql = "UPDATE categories SET name = ? WHERE id = ?";
        Jdbc.change(c, sql, name, id);
    }

    public void setActive(Connection c, long id, boolean active) throws SQLException {
        Jdbc.change(c, "UPDATE categories SET active = ? WHERE id = ?", active, id);
    }

    public void delete(Connection c, long id) throws SQLException {
        Jdbc.change(c, "DELETE FROM categories WHERE id = ?", id);
    }
}
