package com.fashionstore.dao;

import java.sql.*;

/** Đếm các việc đang chờ nhân viên xử lý để hiển thị ở trang chủ quản trị. */
public final class StaffDashboardDAO {
    /** Còn bán được từ mức này trở xuống thì coi là sắp hết. */
    public static final int LOW_STOCK = 5;

    public record Summary(int pendingOrders, int confirmedOrders, int ordersToShip,
                          int pendingShipments, int failedShipments, int codToCollect, int lowStock, int refundDue) {
        public int getPendingOrders() { return pendingOrders; }
        public int getConfirmedOrders() { return confirmedOrders; }
        public int getOrdersToShip() { return ordersToShip; }
        public int getPendingShipments() { return pendingShipments; }
        public int getFailedShipments() { return failedShipments; }
        public int getCodToCollect() { return codToCollect; }
        public int getLowStock() { return lowStock; }
        public int getRefundDue() { return refundDue; }
    }

    public Summary summary(Connection c) throws SQLException {
        String sql = """
                SELECT (SELECT count(*) FROM orders WHERE status='PENDING'),
                       (SELECT count(*) FROM orders WHERE status='CONFIRMED'),
                       (SELECT count(*) FROM orders o WHERE o.status='PROCESSING'
                            AND NOT EXISTS (SELECT 1 FROM shipments s WHERE s.order_id=o.id)),
                       (SELECT count(*) FROM shipments WHERE status='PENDING'),
                       (SELECT count(*) FROM shipments WHERE status='FAILED'),
                       (SELECT count(*) FROM orders o JOIN payments p ON p.id=o.payment_id
                            WHERE o.status='DELIVERED' AND p.method='COD' AND p.status='PENDING'),
                       (SELECT count(*) FROM inventory_items WHERE on_hand-reserved<=?),
                       (SELECT count(*) FROM orders o JOIN payments p ON p.id=o.payment_id
                            WHERE o.status='CANCELLED' AND p.status='PAID')
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, LOW_STOCK);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Summary(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4),
                        rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getInt(8));
            }
        }
    }
}
