package com.fashionstore.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.NoSuchElementException;

public abstract class CatalogHttpServlet extends HttpServlet {
    @Override
    protected final void service(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("X-Content-Type-Options", "nosniff");
        try {
            switch (req.getMethod()) {
                case "GET": get(req, res); break;
                case "POST":
                    if (!"1".equals(req.getHeader("X-Catalog-Request"))) {
                        error(res, 403, "Missing X-Catalog-Request header");
                        return;
                    }
                    post(req, res);
                    break;
                default: error(res, 405, "Unsupported method");
            }
        } catch (NoSuchElementException ex) {
            error(res, 404, "Resource not found");
        } catch (IllegalArgumentException ex) {
            error(res, 400, ex.getMessage());
        } catch (IllegalStateException ex) {
            error(res, 409, ex.getMessage());
        } catch (SQLException ex) {
            String state = ex.getSQLState();
            if ("23503".equals(state) || "23505".equals(state)) {
                error(res, 409, "Duplicate value or referenced resource");
            } else if ("23514".equals(state) || "22001".equals(state)) {
                error(res, 400, "Invalid field value");
            } else {
                log("Catalog database error", ex);
                error(res, 500, "Database operation failed");
            }
        }
    }

    protected abstract void get(HttpServletRequest req, HttpServletResponse res)
            throws IOException, SQLException;

    protected void post(HttpServletRequest req, HttpServletResponse res)
            throws IOException, ServletException, SQLException {
        error(res, 405, "Read-only resource");
    }

    protected static long id(HttpServletRequest req, String name) {
        try {
            long value = Long.parseLong(req.getParameter(name));
            if (value > 0) return value;
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("Invalid " + name);
    }

    protected static int number(HttpServletRequest req, String name, int fallback, int min) {
        String raw = req.getParameter(name);
        if (raw == null) return fallback;
        try {
            int value = Integer.parseInt(raw);
            if (value >= min) return value;
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("Invalid " + name);
    }

    protected static String value(HttpServletRequest req, String key) {
        String value = req.getParameter(key);
        return value == null ? "" : value;
    }

    protected static void result(HttpServletResponse res, int status, String json) throws IOException {
        res.setStatus(status);
        res.getWriter().write(json);
    }

    protected static void error(HttpServletResponse res, int status, String message) throws IOException {
        result(res, status, "{\"error\":" + CatalogJson.quote(message == null ? "Invalid request" : message) + "}");
    }
}
