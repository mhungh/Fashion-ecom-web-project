package com.fashionstore.controller.store;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.CatalogHttpServlet;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.ImageStorageService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.file.*;
import java.sql.SQLException;

@WebServlet("/media")
public class ProductMediaServlet extends CatalogHttpServlet {
    private static final String BANNER = "62baf7ff-88cc-5a06-9e9b-768f06579071.jpg";
    private final CatalogService catalog = new CatalogService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String filename = BANNER;
        if (!"mute".equals(req.getParameter("banner"))) {
            long imageId = id(req, "id");
            filename = CatalogDatabase.transaction(c -> catalog.media(c, imageId).getFilename());
        }
        ImageStorageService storage = new ImageStorageService(getServletContext().getRealPath("/"));
        Path path = storage.path(filename);
        try (InputStream in = Files.newInputStream(path)) {
            String ext = filename.substring(filename.lastIndexOf('.') + 1);
            res.setContentType(ext.equals("jpg") ? "image/jpeg" : "image/" + ext);
            res.setHeader("Cache-Control", "private, max-age=120");
            res.setContentLengthLong(Files.size(path));
            in.transferTo(res.getOutputStream());
        } catch (NoSuchFileException ex) {
            error(res, 404, "Image file missing");
        }
    }
}
