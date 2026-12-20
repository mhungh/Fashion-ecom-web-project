package com.fashionstore.controller.admin;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.*;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.integration.inventory.JdbcInventoryStockPort;
import com.fashionstore.service.ProductService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/admin/products")
public class AdminProductServlet extends CatalogHttpServlet {
    private final ProductDAO dao = new ProductDAO();
    private final ProductService service = new ProductService(new JdbcInventoryStockPort());

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String body = CatalogDatabase.transaction(c -> {
            if (req.getParameter("id") != null) return CatalogJson.json(dao.get(c, id(req, "id")));
            return CatalogJson.listProduct(dao.list(c));
        });
        result(res, 200, body);
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String action = value(req, "action");
        if (action.equals("create")) {
            long key = CatalogDatabase.transaction(c ->
                    service.createProduct(c, id(req, "categoryId"), value(req, "name"), value(req, "description")));
            result(res, 201, "{\"id\":" + key + "}");
            return;
        }
        long key = id(req, "id");
        CatalogDatabase.transaction(c -> {
            switch (action) {
                case "update":
                    service.updateProduct(c, key, value(req, "name"), value(req, "description"));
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
