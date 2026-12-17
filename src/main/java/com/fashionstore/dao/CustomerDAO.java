
package com.fashionstore.dao;

import com.fashionstore.model.Customer;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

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
                       u.is_active, u.auth_version, cu.full_name, cu.phone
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

    public List<Customer> findAll(Connection c, int limit, int offset) throws SQLException {
        String sql = """
                SELECT u.id, u.email, u.is_active, u.auth_version, cu.full_name, cu.phone
                FROM users u JOIN customers cu ON u.id = cu.user_id
                ORDER BY u.id LIMIT ? OFFSET ?
                """;
        List<Customer> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Customer item = new Customer();
                    item.setId(rs.getLong("id"));
                    item.setEmail(rs.getString("email"));
                    item.setActive(rs.getBoolean("is_active"));
                    item.setFullName(rs.getString("full_name"));
                    item.setPhone(rs.getString("phone"));
                    result.add(item);
                }
            }
        }
        return result;
    }

    public boolean lockActiveCustomer(Connection c, long customerId) throws SQLException {
        String sql = """
                SELECT cu.user_id FROM customers cu JOIN users u ON u.id = cu.user_id
                WHERE cu.user_id = ? AND u.is_active = TRUE FOR UPDATE OF cu, u
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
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
