package com.fashionstore.controller.store;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.CatalogHttpServlet;
import com.fashionstore.model.ProductImage;
import com.fashionstore.service.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.file.*;
import java.sql.*;

@WebServlet("/media")
public class ProductMediaServlet extends CatalogHttpServlet {
    private final CatalogService catalog = new CatalogService();

    protected void get(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        ProductImage image = CatalogDatabase.transaction(c -> {
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            return catalog.media(c, id(req, "id"));
        });
        ImageStorageService storage = new ImageStorageService(getServletContext().getRealPath("/"));
        Path path = storage.path(image.getFilename());
        try (InputStream in = Files.newInputStream(path)) {
            String ext = image.getFilename().substring(image.getFilename().lastIndexOf('.') + 1);
            res.setContentType(ext.equals("jpg") ? "image/jpeg" : "image/" + ext);
            in.transferTo(res.getOutputStream());
        } catch (NoSuchFileException ex) {
            error(res, 404, "Image file missing");
        }
    }
}
