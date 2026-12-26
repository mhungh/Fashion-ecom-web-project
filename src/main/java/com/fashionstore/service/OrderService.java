package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

public final class OrderService {
    private final OrderDAO orders;
    private final OrderItemDAO items;
    private final OrderStatusHistoryDAO history;
    private final ShipmentDAO shipments;
    private final InventoryService inventory;
    private final TransactionManager transactions;
    private final EmailOutboxDAO emails = new EmailOutboxDAO();

    public OrderService(OrderDAO orders, OrderItemDAO items, OrderStatusHistoryDAO history,
                        ShipmentDAO shipments, InventoryService inventory, TransactionManager transactions) {
        this.orders = orders; this.items = items; this.history = history; this.shipments = shipments;
        this.inventory = inventory; this.transactions = transactions;
    }

    public List<Order> list(int limit) {
        int bounded = Math.max(1, Math.min(limit, 100));
        return transactions.inTransaction(c -> orders.findRecent(c, bounded));
    }

    public OrderDetail get(long id) {
        return transactions.inTransaction(c -> {
            Order order = requireOrder(c, id, false);
            order.setItems(items.findByOrder(c, id));
            return new OrderDetail(order, order.getItems(), history.findByOrder(c, id),
                    shipments.findByOrder(c, id), new PaymentDAO().findByOrder(c,id,false));
        });
    }

    public Order transition(long id, OrderStatus target, long actorId, String reason) {
        if (target == null) throw new ValidationException("target status is required");
        return transactions.inTransaction(c -> {
            Order current = requireOrder(c, id, true);
            if (target == OrderStatus.CANCELLED) return cancel(c, current, actorId, reason);
            if (!isStaffTransitionAllowed(current.status(), target))
                throw new ConflictException("Order transition is not allowed");
            change(c, current.id(), current.status(), target, actorId, reason);
            if (target == OrderStatus.CONFIRMED) emails.enqueue(c, current.id(), target);
            return requireOrder(c, id, false);
        });
    }

    private Order cancel(Connection c, Order current, long actorId, String reason) throws SQLException {
        Shipment shipment = shipments.findByOrder(c, current.id());
        ShipmentStatus shipmentStatus = shipment == null ? null : shipment.status();
        if (!canCancelWithShipment(current.status(), shipmentStatus))
            throw new ConflictException("Order can no longer be cancelled");
        new PaymentService(transactions).cancelPending(c, current.id());
        // Claim source states before stock effects; rollback restores all changes if any release fails.
        change(c, current.id(), current.status(), OrderStatus.CANCELLED, actorId, reason);
        if (shipmentStatus == ShipmentStatus.PENDING
                && !shipments.transition(c, shipment.id(), ShipmentStatus.PENDING, ShipmentStatus.CANCELLED))
            throw new ConflictException("Shipment was changed concurrently");
        for (OrderItem item : items.findByOrder(c, current.id()).stream()
                .sorted(Comparator.comparing(OrderItem::sku).thenComparingLong(OrderItem::variantId)).toList()) {
            inventory.release(c, item.variantId(), item.quantity());
        }
        return requireOrder(c, current.id(), false);
    }

    /**
     * Checkout-only integration contract. The external validator must verify customer/address ownership,
     * active variants and obtain canonical SKU/snapshot/prices from server-side product data. There is
     * intentionally no HTTP endpoint for this method and this method never accepts client prices.
     */
    public long createOrder(Connection c, CreateRequest request, ExternalOrderValidator validator) {
        Objects.requireNonNull(c); Objects.requireNonNull(validator);
        requireCallerTransaction(c);
        if (request == null || request.lines() == null || request.lines().isEmpty())
            throw new ValidationException("At least one item is required");
        ValidatedOrder validated = validator.validate(c, request);
        if (validated == null || validated.customerId() != request.sessionCustomerId())
            throw new ValidationException("Validated customer does not match the authenticated customer");
        List<CanonicalLine> lines = aggregateAndValidate(validated.lines());
        assertRequestedQuantities(request.lines(), lines);
        BigDecimal subtotal = lines.stream().map(line -> OrderItem.calculateLineTotal(line.unitPrice(), line.quantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        requireMoney(validated.discount(), "discount"); requireMoney(validated.shippingFee(), "shippingFee");
        BigDecimal total = Order.calculate(subtotal, validated.discount(), validated.shippingFee());
        if (total.signum() < 0) throw new ValidationException("Order total must not be negative");
        try {
            // Aggregate first, then reserve in stable SKU order to reduce multi-SKU deadlock risk.
            for (CanonicalLine line : lines) inventory.reserve(c, line.variantId(), line.quantity());
            Order draft = new Order(0, "ORD-" + UUID.randomUUID(), validated.customerId(), null,
                    OrderStatus.PENDING, subtotal, validated.discount(), validated.shippingFee(), total,
                    required(validated.recipientName(), "recipientName"),
                    required(validated.recipientPhone(), "recipientPhone"),
                    required(validated.shippingAddress(), "shippingAddress"), null, null);
            long orderId = orders.insert(c, draft);
            for (CanonicalLine line : lines) {
                items.insert(c, new OrderItem(0, orderId, line.variantId(), line.sku(), line.productName(),
                        line.color(), line.size(), line.unitPrice(), line.quantity(),
                        OrderItem.calculateLineTotal(line.unitPrice(), line.quantity())));
            }
            history.append(c, orderId, null, OrderStatus.PENDING, null, "Created by checkout");
            emails.enqueue(c, orderId, OrderStatus.PENDING);
            return orderId;
        } catch (SQLException e) {
            throw new DataAccessException("Order creation failed", e);
        }
    }

    public static boolean isStaffTransitionAllowed(OrderStatus from, OrderStatus to) {
        return (from == OrderStatus.PENDING && to == OrderStatus.CONFIRMED)
                || (from == OrderStatus.CONFIRMED && to == OrderStatus.PROCESSING);
    }
    public static boolean canCancel(OrderStatus status) {
        return status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED
                || status == OrderStatus.PROCESSING;
    }
    public static boolean canCancelWithShipment(OrderStatus orderStatus, ShipmentStatus shipmentStatus) {
        return canCancel(orderStatus) && (shipmentStatus == null
                || shipmentStatus == ShipmentStatus.PENDING
                || shipmentStatus == ShipmentStatus.CANCELLED);
    }
    private void requireCallerTransaction(Connection connection) {
        try {
            if (connection.getAutoCommit())
                throw new IllegalStateException("createOrder requires an existing caller-managed transaction");
        } catch (SQLException e) {
            throw new DataAccessException("Could not verify caller transaction", e);
        }
    }

    private List<CanonicalLine> aggregateAndValidate(List<CanonicalLine> source) {
        if (source == null || source.isEmpty()) throw new ValidationException("Validated items are required");
        Map<Long, CanonicalLine> aggregate = new HashMap<>();
        for (CanonicalLine line : source) {
            validateLine(line);
            aggregate.merge(line.variantId(), line, (a, b) -> {
                if (!sameSnapshot(a, b)) throw new ValidationException("Conflicting SKU snapshots");
                try { return new CanonicalLine(a.variantId(), a.sku(), a.productName(), a.color(), a.size(),
                        a.unitPrice(), Math.addExact(a.quantity(), b.quantity())); }
                catch (ArithmeticException e) { throw new ValidationException("Quantity is too large"); }
            });
        }
        return aggregate.values().stream()
                .sorted(Comparator.comparing(CanonicalLine::sku).thenComparingLong(CanonicalLine::variantId)).toList();
    }
    private void assertRequestedQuantities(List<RequestedLine> requested, List<CanonicalLine> canonical) {
        Map<Long, Integer> expected = new HashMap<>();
        for (RequestedLine line : requested) {
            if (line == null || line.variantId() <= 0 || line.quantity() <= 0)
                throw new ValidationException("Invalid requested item");
            try { expected.merge(line.variantId(), line.quantity(), Math::addExact); }
            catch (ArithmeticException e) { throw new ValidationException("Quantity is too large"); }
        }
        Map<Long, Integer> actual = new HashMap<>();
        for (CanonicalLine line : canonical) actual.put(line.variantId(), line.quantity());
        if (!expected.equals(actual))
            throw new ValidationException("Validated items do not match requested quantities");
    }
    private boolean sameSnapshot(CanonicalLine a, CanonicalLine b) {
        return a.sku().equals(b.sku()) && a.productName().equals(b.productName())
                && Objects.equals(a.color(), b.color()) && Objects.equals(a.size(), b.size())
                && a.unitPrice().compareTo(b.unitPrice()) == 0;
    }
    private void validateLine(CanonicalLine line) {
        if (line == null || line.variantId() <= 0 || line.quantity() <= 0)
            throw new ValidationException("Invalid validated item");
        required(line.sku(), "sku"); required(line.productName(), "productName");
        requireMoney(line.unitPrice(), "unitPrice");
    }
    private void requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum() < 0 || value.scale() > 2)
            throw new ValidationException(field + " must be non-negative with at most 2 decimals");
    }
    private String required(String value, String field) {
        if (value == null || value.isBlank()) throw new ValidationException(field + " is required");
        return value.trim();
    }
    private Order requireOrder(Connection c, long id, boolean lock) throws SQLException {
        if (id <= 0) throw new ValidationException("orderId must be positive");
        Order order = lock ? orders.findByIdForUpdate(c, id) : orders.findById(c, id);
        if (order == null) throw new NotFoundException("Order not found");
        return order;
    }
    private void change(Connection c, long id, OrderStatus from, OrderStatus to, long actor, String reason)
            throws SQLException {
        if (!orders.transition(c, id, from, to)) throw new ConflictException("Order was changed concurrently");
        history.append(c, id, from, to, actor, normalizeReason(reason));
    }
    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) return "Staff operation";
        return reason.trim().substring(0, Math.min(reason.trim().length(), 500));
    }

    public record OrderDetail(Order order, List<OrderItem> items,
                              List<OrderStatusHistory> history, Shipment shipment, Payment payment) {}
    public record RequestedLine(long variantId, int quantity) {}
    public record CreateRequest(long sessionCustomerId, Long addressId, List<RequestedLine> lines) {}
    public record CanonicalLine(long variantId, String sku, String productName, String color,
                                String size, BigDecimal unitPrice, int quantity) {}
    public record ValidatedOrder(long customerId, String recipientName, String recipientPhone,
                                 String shippingAddress, BigDecimal discount, BigDecimal shippingFee,
                                 List<CanonicalLine> lines) {}
    @FunctionalInterface public interface ExternalOrderValidator {
        ValidatedOrder validate(Connection connection, CreateRequest request);
    }
}
