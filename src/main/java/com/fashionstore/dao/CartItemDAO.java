
package com.fashionstore.dao;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class CartItemDAO {

    public void addItem(Connection c, long cartId,
                        long variantId, int quantity)
            throws SQLException {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng không hợp lệ");
        }

        String sql = """
                INSERT INTO cart_items(cart_id, variant_id, quantity)
                VALUES (?, ?, ?)
                ON CONFLICT (cart_id, variant_id)
                DO UPDATE SET quantity =
                    cart_items.quantity + EXCLUDED.quantity
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, cartId);
            ps.setLong(2, variantId);
            ps.setInt(3, quantity);

            ps.executeUpdate();
        }
    }

    public Map<Long, Integer> findByCartId(
            Connection c, long cartId)
            throws SQLException {

        String sql = """
                SELECT variant_id, quantity
                FROM cart_items
                WHERE cart_id = ?
                ORDER BY variant_id
                """;

        Map<Long, Integer> items = new LinkedHashMap<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, cartId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    long variantId = rs.getLong("variant_id");
                    int quantity = rs.getInt("quantity");

                    items.put(variantId, quantity);
                }
            }
        }

        return items;
    }

    public int findQuantity(Connection c, long cartId,
                            long variantId)
            throws SQLException {

        String sql = """
                SELECT quantity
                FROM cart_items
                WHERE cart_id = ? AND variant_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, cartId);
            ps.setLong(2, variantId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("quantity");
                }

                return 0;
            }
        }
    }

    public boolean updateQuantity(
            Connection c, long cartId,
            long variantId, int quantity)
            throws SQLException {

        if (quantity < 0) {
            throw new IllegalArgumentException("Số lượng không hợp lệ");
        }

        if (quantity == 0) {
            return delete(c, cartId, variantId);
        }

        String sql = """
                UPDATE cart_items
                SET quantity = ?
                WHERE cart_id = ? AND variant_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, quantity);
            ps.setLong(2, cartId);
            ps.setLong(3, variantId);

            return ps.executeUpdate() == 1;
        }
    }

    public boolean delete(Connection c, long cartId,
                          long variantId)
            throws SQLException {

        String sql = """
                DELETE FROM cart_items
                WHERE cart_id = ? AND variant_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, cartId);
            ps.setLong(2, variantId);

            return ps.executeUpdate() == 1;
        }
    }

    public void clearCart(Connection c, long cartId)
            throws SQLException {

        String sql = """
                DELETE FROM cart_items
                WHERE cart_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, cartId);

            ps.executeUpdate();
        }
    }
}
