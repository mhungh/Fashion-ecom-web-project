package com.fashionstore.controller.store;

import com.fashionstore.dto.ProductFilter;
import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.*;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/catalog")
public class CatalogServlet extends CatalogHttpServlet {
    private final CatalogService catalog = new CatalogService();

    protected void get(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        long category = req.getParameter("categoryId") == null ? 0 : id(req, "categoryId");
        int page = number(req, "page", 1, 1);
        ProductFilter filter = new ProductFilter(value(req, "q"), category, value(req, "size"), value(req, "color"),
                optionalPrice(req, "minPrice"), optionalPrice(req, "maxPrice"), page);
        String body = CatalogDatabase.transaction(c ->
                CatalogJson.listProduct(catalog.search(c, filter)));
        result(res, 200, body);
    }
    private java.math.BigDecimal optionalPrice(HttpServletRequest req, String field) {
        String text = value(req, field);
        return text.isBlank() ? null : com.fashionstore.service.ProductService.price(text);
    }
}
