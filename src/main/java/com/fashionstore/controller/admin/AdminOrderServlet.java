package com.fashionstore.controller.admin;

import com.fashionstore.dao.*;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.service.*;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import javax.sql.DataSource;

@WebServlet("/api/admin/orders")
public final class AdminOrderServlet extends HttpServlet {
    private OrderService service;
    @Override public void init() throws ServletException {
        DataSource ds = AdminApiSupport.dataSource(getServletContext());
        TransactionManager tx = new TransactionManager(ds);
        InventoryService inventory = new InventoryService(new InventoryItemDAO(), tx);
        service = new OrderService(new OrderDAO(), new OrderItemDAO(), new OrderStatusHistoryDAO(),
                new ShipmentDAO(), inventory, tx);
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AdminApiSupport.actor(req);
        String id = req.getParameter("id");
        AdminApiSupport.json(resp, id == null ? service.list(parseLimit(req))
                : service.get(parsePositive(id, "id")));
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = AdminApiSupport.actor(req);
        Transition body = AdminApiSupport.JSON.readValue(req.getInputStream(), Transition.class);
        AdminApiSupport.json(resp, service.transition(body.orderId(), body.target(),
                actor.staffId(), body.reason()));
    }
    private int parseLimit(HttpServletRequest req) {
        String value = req.getParameter("limit");
        return value == null ? 50 : (int) parsePositive(value, "limit");
    }
    private long parsePositive(String value, String name) {
        try {
            long parsed = Long.parseLong(value);
            if (parsed <= 0) throw new IllegalArgumentException(name);
            return parsed;
        } catch (NumberFormatException e) { throw new IllegalArgumentException(name); }
    }
    public record Transition(long orderId, OrderStatus target, String reason) {}
}
