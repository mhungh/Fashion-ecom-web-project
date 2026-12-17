package com.fashionstore.dao;

import com.fashionstore.model.Category;
import java.sql.*;
import java.util.*;

public final class CategoryDAO {
    public List<Category> list(Connection c, boolean activeOnly) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT id,name,active FROM categories"
                + (activeOnly ? " WHERE active" : "") + " ORDER BY name,id");
             ResultSet r = s.executeQuery()) {
            List<Category> result = new ArrayList<>();
            while (r.next()) result.add(map(r));
            return result;
        }
    }
    public Category find(Connection c, long id) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT id,name,active FROM categories WHERE id=?")) {
            s.setLong(1,id);
            try (ResultSet r = s.executeQuery()) { return r.next() ? map(r) : null; }
        }
    }
    public long insert(Connection c, String name, boolean active) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("INSERT INTO categories(name,active) VALUES (?,?) RETURNING id")) {
            s.setString(1,name); s.setBoolean(2,active);
            try (ResultSet r = s.executeQuery()) { r.next(); return r.getLong(1); }
        }
    }
    public boolean update(Connection c,long id,String name,boolean active) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("UPDATE categories SET name=?,active=? WHERE id=?")) {
            s.setString(1,name); s.setBoolean(2,active); s.setLong(3,id);
            return s.executeUpdate()==1;
        }
    }
    private Category map(ResultSet r) throws SQLException {
        return new Category(r.getLong("id"),r.getString("name"),r.getBoolean("active"));
    }
}
