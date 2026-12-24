package com.fashionstore.controller.store;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.*;
import com.fashionstore.dto.ProductDetailView;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/product")
public class ProductDetailServlet extends CatalogHttpServlet {
    private final CatalogService catalog = new CatalogService();

    protected void get(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        ProductDetailView view = CatalogDatabase.transaction(c -> {
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            return catalog.detail(c, id(req, "id"));
        });
        result(res, 200, "{\"product\":" + CatalogJson.json(view.getProduct())
                + ",\"variants\":" + CatalogJson.listProductVariant(view.getVariants())
                + ",\"images\":" + CatalogJson.listProductImage(view.getImages()) + "}");
    }
}
