package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.enums.*;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;

public final class ShipmentService {
    private final ShipmentDAO shipments;
    private final OrderDAO orders;
    private final OrderItemDAO items;
    private final OrderStatusHistoryDAO history;
    private final InventoryService inventory;
    private final TransactionManager transactions;
    private final EmailOutboxDAO emails = new EmailOutboxDAO();

    public ShipmentService(ShipmentDAO shipments, OrderDAO orders, OrderItemDAO items,
                           OrderStatusHistoryDAO history, InventoryService inventory,
                           TransactionManager transactions) {
        this.shipments = shipments; this.orders = orders; this.items = items; this.history = history;
        this.inventory = inventory; this.transactions = transactions;
    }

    public List<Shipment> list(int limit) {
        return transactions.inTransaction(c -> shipments.findRecent(c, Math.max(1, Math.min(limit, 100))));
    }

    public Shipment create(long orderId, String carrier, String tracking) {
        String cleanCarrier = required(carrier, "carrier", 100);
        String cleanTracking = required(tracking, "trackingNumber", 150);
        return transactions.inTransaction(c -> {
            Order order = requireOrder(c, orderId);
            if (order.status() != OrderStatus.PROCESSING)
                throw new ConflictException("Shipment requires a PROCESSING order");
            if (shipments.findByOrder(c, orderId) != null)
                throw new ConflictException("Order already has a shipment");
            try {
                long id = shipments.insert(c, orderId, cleanCarrier, cleanTracking);
                return shipments.findById(c, id);
            } catch (SQLException e) {
                if ("23505".equals(e.getSQLState())) throw new ConflictException("Order already has a shipment");
                throw e;
            }
        });
    }

    public Shipment transition(long shipmentId, ShipmentStatus target, long actor, String reason) {
        if (target == null) throw new ValidationException("target status is required");
        return transactions.inTransaction(c -> {
            Shipment current = shipments.findById(c, shipmentId);
            if (current == null) throw new NotFoundException("Shipment not found");
            Order order = requireOrder(c, current.orderId()); // lock order before side effects
            if (!isAllowed(current.status(), target)) throw new ConflictException("Shipment transition is not allowed");
            if (current.status() == ShipmentStatus.PENDING && target == ShipmentStatus.SHIPPED) {
                dispatch(c, current, order, actor, reason);
            } else if (target == ShipmentStatus.DELIVERED) {
                deliver(c, current, order, actor, reason);
            } else {
                // FAILED keeps order SHIPPED; FAILED -> IN_TRANSIT is retry and never deducts stock.
                changeShipment(c, current.id(), current.status(), target);
            }
            return shipments.findById(c, shipmentId);
        });
    }

    private void dispatch(Connection c, Shipment shipment, Order order, long actor, String reason) throws SQLException {
        if (order.status() != OrderStatus.PROCESSING)
            throw new ConflictException("Dispatch requires a PROCESSING order");
        // Claim both source states before inventory effects. Entire operation rolls back on any SKU conflict.
        changeShipment(c, shipment.id(), ShipmentStatus.PENDING, ShipmentStatus.SHIPPED);
        if (!orders.transition(c, order.id(), OrderStatus.PROCESSING, OrderStatus.SHIPPED))
            throw new ConflictException("Order was changed concurrently");
        for (OrderItem item : items.findByOrder(c, order.id()).stream()
                .sorted(Comparator.comparing(OrderItem::sku).thenComparingLong(OrderItem::variantId)).toList()) {
            inventory.deduct(c, item.variantId(), item.quantity());
        }
        history.append(c, order.id(), OrderStatus.PROCESSING, OrderStatus.SHIPPED, actor, reason(reason));
        emails.enqueue(c, order.id(), OrderStatus.SHIPPED);
    }

    private void deliver(Connection c, Shipment shipment, Order order, long actor, String reason) throws SQLException {
        if (order.status() != OrderStatus.SHIPPED
                || (shipment.status() != ShipmentStatus.SHIPPED && shipment.status() != ShipmentStatus.IN_TRANSIT))
            throw new ConflictException("Only an active shipped shipment can be delivered");
        changeShipment(c, shipment.id(), shipment.status(), ShipmentStatus.DELIVERED);
        if (!orders.transition(c, order.id(), OrderStatus.SHIPPED, OrderStatus.DELIVERED))
            throw new ConflictException("Order was changed concurrently");
        history.append(c, order.id(), OrderStatus.SHIPPED, OrderStatus.DELIVERED, actor, reason(reason));
        // Payment state is intentionally not touched by shipment lifecycle.
    }

    public static boolean isAllowed(ShipmentStatus from, ShipmentStatus to) {
        // A pending shipment is cancelled only as part of OrderService's atomic whole-order cancellation.
        return (from == ShipmentStatus.PENDING && to == ShipmentStatus.SHIPPED)
                || (from == ShipmentStatus.SHIPPED && (to == ShipmentStatus.IN_TRANSIT
                    || to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
                || (from == ShipmentStatus.IN_TRANSIT && (to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
                || (from == ShipmentStatus.FAILED && to == ShipmentStatus.IN_TRANSIT);
    }
    private Order requireOrder(Connection c, long id) throws SQLException {
        Order order = orders.findByIdForUpdate(c, id);
        if (order == null) throw new NotFoundException("Order not found");
        return order;
    }
    private void changeShipment(Connection c, long id, ShipmentStatus from, ShipmentStatus to) throws SQLException {
        if (!shipments.transition(c, id, from, to))
            throw new ConflictException("Shipment was changed concurrently");
    }
    private String required(String value, String field, int max) {
        if (value == null || value.isBlank()) throw new ValidationException(field + " is required");
        String clean = value.trim();
        if (clean.length() > max) throw new ValidationException(field + " is too long");
        return clean;
    }
    private String reason(String value) {
        if (value == null || value.isBlank()) return "Shipment operation";
        String clean = value.trim(); return clean.substring(0, Math.min(500, clean.length()));
    }
}
