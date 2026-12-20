package com.fashionstore.controller.admin;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.*;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.integration.inventory.JdbcInventoryStockPort;
import com.fashionstore.service.ProductService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/admin/variants")
public class AdminVariantServlet extends CatalogHttpServlet {
    private final ProductVariantDAO dao = new ProductVariantDAO();
    private final ProductService service = new ProductService(new JdbcInventoryStockPort());

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String body = CatalogDatabase.transaction(c -> {
            if (req.getParameter("id") != null) return CatalogJson.json(dao.get(c, id(req, "id")));
            return CatalogJson.listProductVariant(dao.list(c, id(req, "productId"), false));
        });
        result(res, 200, body);
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String action = value(req, "action");
        if (action.equals("create")) {
            long key = CatalogDatabase.transaction(c ->
                    service.createVariant(c, id(req, "productId"), value(req, "sku"),
                            value(req, "size"), value(req, "color"), value(req, "price")));
            result(res, 201, "{\"id\":" + key + "}");
            return;
        }
        long key = id(req, "id");
        CatalogDatabase.transaction(c -> {
            switch (action) {
                case "update":
                    service.updateVariant(c, key, value(req, "sku"), value(req, "size"),
                            value(req, "color"), value(req, "price"));
                    break;
                case "activate": dao.setActive(c, key, true); break;
                case "disable": dao.setActive(c, key, false); break;
                case "delete": service.deleteVariant(c, key); break;
                default: throw new IllegalArgumentException("Invalid action");
            }
            return null;
        });
        res.setStatus(204);
    }
}
