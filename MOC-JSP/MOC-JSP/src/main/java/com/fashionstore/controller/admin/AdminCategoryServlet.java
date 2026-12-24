package com.fashionstore.controller.admin;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.*;
import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.service.CategoryService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/admin/categories")
public class AdminCategoryServlet extends CatalogHttpServlet {
    private final CategoryDAO dao = new CategoryDAO();
    private final CategoryService service = new CategoryService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String body = CatalogDatabase.transaction(c -> {
            if (req.getParameter("id") != null) return CatalogJson.json(dao.get(c, id(req, "id")));
            return CatalogJson.listCategory(dao.list(c));
        });
        result(res, 200, body);
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String action = value(req, "action");
        if (action.equals("create")) {
            long key = CatalogDatabase.transaction(c ->
                    service.create(c, value(req, "name")));
            result(res, 201, "{\"id\":" + key + "}");
            return;
        }
        long key = id(req, "id");
        CatalogDatabase.transaction(c -> {
            switch (action) {
                case "update":
                    service.update(c, key, value(req, "name"));
                    break;
                case "activate": dao.setActive(c, key, true); break;
                case "disable": dao.setActive(c, key, false); break;
                case "delete": dao.delete(c, key); break;
                default: throw new IllegalArgumentException("Invalid action");
            }
            return null;
        });
        res.setStatus(204);
    }
}
