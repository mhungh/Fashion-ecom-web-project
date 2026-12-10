package com.fashionstore.controller.admin;

import com.fashionstore.dao.InventoryItemDAO;
import com.fashionstore.service.InventoryService;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import javax.sql.DataSource;

@WebServlet("/api/admin/inventory")
public final class AdminInventoryServlet extends HttpServlet {
    private InventoryService service;
    @Override public void init() throws ServletException {
        DataSource ds = AdminApiSupport.dataSource(getServletContext());
        service = new InventoryService(new InventoryItemDAO(), new TransactionManager(ds));
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AdminApiSupport.actor(req);
        AdminApiSupport.json(resp, service.list());
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AdminApiSupport.actor(req);
        Adjustment body = AdminApiSupport.JSON.readValue(req.getInputStream(), Adjustment.class);
        AdminApiSupport.json(resp, service.adjust(body.variantId(), body.delta()));
    }
    public record Adjustment(long variantId, int delta) {}
}
