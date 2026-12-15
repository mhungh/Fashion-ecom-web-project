
package com.fashionstore.dao;

import com.fashionstore.model.Customer;

import java.sql.*;

public class CustomerDAO {

    public void insert(Connection c, Customer customer)
            throws SQLException {

        String sql = """
                INSERT INTO customers(user_id, full_name, phone)
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, customer.getId());
            ps.setString(2, customer.getFullName());
            ps.setString(3, customer.getPhone());

            ps.executeUpdate();
        }
    }

    public Customer findById(Connection c, long id)
            throws SQLException {

        String sql = """
                SELECT u.id, u.email, u.password_hash,
                       u.is_active, cu.full_name, cu.phone
                FROM users u
                JOIN customers cu ON u.id = cu.user_id
                WHERE u.id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return map(rs);
                }

                return null;
            }
        }
    }

    public boolean update(Connection c, Customer customer)
            throws SQLException {

        String sql = """
                UPDATE customers
                SET full_name = ?, phone = ?
                WHERE user_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getPhone());
            ps.setLong(3, customer.getId());

            return ps.executeUpdate() == 1;
        }
    }

    private Customer map(ResultSet rs) throws SQLException {

        Customer customer = new Customer();

        UserDAO.mapCommon(rs, customer);

        customer.setFullName(rs.getString("full_name"));
        customer.setPhone(rs.getString("phone"));

        return customer;
    }
}
