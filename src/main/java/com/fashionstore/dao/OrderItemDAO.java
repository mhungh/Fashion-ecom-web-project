package com.fashionstore.dao;

import com.fashionstore.model.OrderItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class OrderItemDAO {
    public void insert(Connection c, OrderItem item) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO order_items(order_id,variant_id,sku,product_name,color,size,unit_price,quantity,line_total) " +
                        "VALUES(?,?,?,?,?,?,?,?,?)")) {
            ps.setLong(1, item.orderId()); ps.setLong(2, item.variantId()); ps.setString(3, item.sku());
            ps.setString(4, item.productName()); ps.setString(5, item.color()); ps.setString(6, item.size());
            ps.setBigDecimal(7, item.unitPrice()); ps.setInt(8, item.quantity());
            ps.setBigDecimal(9, item.lineTotal());
            if (ps.executeUpdate() != 1) throw new SQLException("Order item insert affected unexpected rows");
        }
    }

    public List<OrderItem> findByOrder(Connection c, long orderId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id,order_id,variant_id,sku,product_name,color,size,unit_price,quantity,line_total " +
                        "FROM order_items WHERE order_id=? ORDER BY id")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                List<OrderItem> result = new ArrayList<>();
                while (rs.next()) result.add(new OrderItem(rs.getLong("id"), rs.getLong("order_id"),
                        rs.getLong("variant_id"), rs.getString("sku"), rs.getString("product_name"),
                        rs.getString("color"), rs.getString("size"), rs.getBigDecimal("unit_price"),
                        rs.getInt("quantity"), rs.getBigDecimal("line_total")));
                return result;
            }
        }
    }
}
