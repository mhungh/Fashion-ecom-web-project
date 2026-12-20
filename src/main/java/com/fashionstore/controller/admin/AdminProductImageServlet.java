package com.fashionstore.controller.admin;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.controller.*;
import com.fashionstore.dao.ProductImageDAO;
import com.fashionstore.service.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.SQLException;
import javax.imageio.ImageIO;

@WebServlet("/admin/images")
@MultipartConfig(maxFileSize = ImageStorageService.MAX_BYTES, maxRequestSize = 6 * 1024 * 1024)
public class AdminProductImageServlet extends CatalogHttpServlet {
    private final ProductImageDAO images = new ProductImageDAO();
    private final ProductImageService service = new ProductImageService();

    @Override
    public void init() {
        ImageIO.scanForPlugins();
    }

    protected void get(HttpServletRequest req, HttpServletResponse res) throws IOException, SQLException {
        String body = CatalogDatabase.transaction(c -> {
            if (req.getParameter("id") != null) return CatalogJson.json(images.get(c, id(req, "id")));
            return CatalogJson.listProductImage(images.list(c, id(req, "productId")));
        });
        result(res, 200, body);
    }

    protected void post(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException, SQLException {
        if (req.getContentType() != null && req.getContentType().startsWith("multipart/form-data")) {
            try {
                req.getParts();
            } catch (IllegalStateException ex) {
                error(res, 413, "Upload exceeds limit");
                return;
            }
        }
        String action = value(req, "action");
        if (action.equals("create")) {
            long productId = id(req, "productId");
            int order = number(req, "sortOrder", 0, 0);
            if (req.getContentType() == null || !req.getContentType().startsWith("multipart/form-data"))
                throw new IllegalArgumentException("Expected multipart/form-data");
            Part part = req.getPart("file");
            if (part == null) throw new IllegalArgumentException("Missing image file");
            ImageStorageService storage = new ImageStorageService(getServletContext().getRealPath("/"));
            String filename;
            try (InputStream input = part.getInputStream()) {
                filename = storage.save(input);
            }
            long key;
            try {
                key = CatalogDatabase.transaction(c -> service.add(c, productId, filename, order));
            } catch (RuntimeException ex) {
                storage.remove(filename);
                throw ex;
            } catch (SQLException ex) {
                // An interrupted commit has an unknown outcome. Preserve the file for reconciliation.
                if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) storage.remove(filename);
                else log("Check upload after database error: " + filename, ex);
                throw ex;
            }
            result(res, 201, "{\"id\":" + key + "}");
            return;
        }
        long key = id(req, "id");
        if (action.equals("delete")) {
            ImageStorageService storage = new ImageStorageService(getServletContext().getRealPath("/"));
            String filename = CatalogDatabase.transaction(c -> service.delete(c, key));
            try {
                storage.remove(filename);
            } catch (IOException ex) {
                log("Remove unreferenced catalog image: " + filename, ex);
            }
        } else if (action.equals("update")) {
            String primary = value(req, "makePrimary");
            if (!primary.isEmpty() && !primary.equals("true") && !primary.equals("false"))
                throw new IllegalArgumentException("Invalid makePrimary");
            CatalogDatabase.transaction(c -> {
                service.update(c, key, number(req, "sortOrder", 0, 0), primary.equals("true"));
                return null;
            });
        } else throw new IllegalArgumentException("Invalid action");
        res.setStatus(204);
    }
}
