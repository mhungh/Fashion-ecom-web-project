package com.fashionstore.dao;

import com.fashionstore.model.Cart;

import java.sql.*;
import java.time.OffsetDateTime;

public class CartDAO {

    public long insert(Connection c, long customerId)
            throws SQLException {

        String sql = """
                INSERT INTO carts(customer_id)
                VALUES (?)
                ON CONFLICT (customer_id) DO NOTHING
                RETURNING id
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, customerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getLong("id");
                }
            }
        }

        Cart cart = findByCustomerId(c, customerId);

        if (cart != null) {
            return cart.getId();
        }

        throw new SQLException("Cannot create cart");
    }

    public Cart findByCustomerId(Connection c, long customerId)
            throws SQLException {

        String sql = """
                SELECT id, customer_id, updated_at
                FROM carts
                WHERE customer_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, customerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return map(rs);
                }

                return null;
            }
        }
    }

    public Cart findByCustomerIdForUpdate(
            Connection c, long customerId)
            throws SQLException {

        String sql = """
                SELECT id, customer_id, updated_at
                FROM carts
                WHERE customer_id = ?
                FOR UPDATE
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, customerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return map(rs);
                }

                return null;
            }
        }
    }

    public boolean updateTimestamp(Connection c, long cartId)
            throws SQLException {

        String sql = """
                UPDATE carts
                SET updated_at = now()
                WHERE id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, cartId);

            return ps.executeUpdate() == 1;
        }
    }

    private Cart map(ResultSet rs) throws SQLException {

        Cart cart = new Cart();

        cart.setId(rs.getLong("id"));
        cart.setCustomerId(rs.getLong("customer_id"));

        cart.setUpdatedAt(
                rs.getObject("updated_at", OffsetDateTime.class));

        return cart;
    }
}
