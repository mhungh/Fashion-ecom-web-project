package com.fashionstore.service;

import com.fashionstore.dao.CategoryDAO;
import java.sql.*;

public class CategoryService {
    private final CategoryDAO categories = new CategoryDAO();

    public long create(Connection c, String name) throws SQLException {
        return categories.create(c, ProductService.required(name, 150));
    }

    public void update(Connection c, long id, String name) throws SQLException {
        categories.update(c, id, ProductService.required(name, 150));
    }
}
