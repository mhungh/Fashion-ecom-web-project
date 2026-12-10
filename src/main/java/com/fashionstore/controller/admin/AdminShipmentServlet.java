package com.fashionstore.controller.admin;

import com.fashionstore.dao.*;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.service.*;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import javax.sql.DataSource;

@WebServlet("/api/admin/shipments")
public final class AdminShipmentServlet extends HttpServlet {
    private ShipmentService service;
    @Override public void init() throws ServletException {
        DataSource ds = AdminApiSupport.dataSource(getServletContext());
        TransactionManager tx = new TransactionManager(ds);
        service = new ShipmentService(new ShipmentDAO(), new OrderDAO(), new OrderItemDAO(),
                new OrderStatusHistoryDAO(), new InventoryService(new InventoryItemDAO(), tx), tx);
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AdminApiSupport.actor(req);
        AdminApiSupport.json(resp, service.list(50));
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = AdminApiSupport.actor(req);
        Command body = AdminApiSupport.JSON.readValue(req.getInputStream(), Command.class);
        Object result = switch (body.action() == null ? "" : body.action()) {
            case "create" -> service.create(body.orderId(), body.carrier(), body.trackingNumber());
            case "transition" -> service.transition(body.shipmentId(), body.target(),
                    actor.staffId(), body.reason());
            default -> throw new ValidationException("Unknown shipment action");
        };
        AdminApiSupport.json(resp, result);
    }
    public record Command(String action, long orderId, long shipmentId, String carrier,
                          String trackingNumber, ShipmentStatus target, String reason) {}
}
