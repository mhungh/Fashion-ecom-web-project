package com.fashionstore.dao;

import com.fashionstore.model.User;
import com.fashionstore.model.Customer;
import com.fashionstore.model.Staff;
import com.fashionstore.enums.StaffRole;

import java.sql.*;

public class UserDAO {

    public long insert(Connection c, User user) throws SQLException {

        String sql = """
                INSERT INTO users(email, password_hash, is_active)
                VALUES (?, ?, ?)
                RETURNING id
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, user.getEmail());
            ps.setString(2, user.getPasswordHash());
            ps.setBoolean(3, user.isActive());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id");
                }

                throw new SQLException("Cannot create user");
            }
        }
    }

    public User findByEmail(Connection c, String email)
            throws SQLException {

        return find(c, "lower(btrim(u.email)) = ?", ps -> ps.setString(1, email));
    }

    public User findById(Connection c, long id) throws SQLException {
        return find(c, "u.id = ?", ps -> ps.setLong(1,id));
    }

    private User find(Connection c, String predicate, Binder binder) throws SQLException {
        String sql = """
                SELECT u.id, u.email, u.password_hash, u.is_active, u.auth_version,
                       cu.user_id AS customer_id,
                       cu.full_name, cu.phone,
                       s.user_id AS staff_id, s.role
                FROM users u
                LEFT JOIN customers cu ON u.id = cu.user_id
                LEFT JOIN staff s ON u.id = s.user_id
                WHERE
                """ + predicate;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            binder.bind(ps);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                return map(rs);
            }
        }
    }

    public boolean updatePassword(Connection c, long id, String oldHash, String newHash) throws SQLException {

        String sql = """
                UPDATE users
                SET password_hash = ?
                WHERE id = ? AND password_hash = ? AND is_active = TRUE
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, newHash);
            ps.setLong(2, id);
            ps.setString(3, oldHash);

            return ps.executeUpdate() == 1;
        }
    }

    public boolean updateActive(Connection c, long id,
                                boolean active)
            throws SQLException {

        String sql = """
                UPDATE users
                SET is_active = ?
                WHERE id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setBoolean(1, active);
            ps.setLong(2, id);

            return ps.executeUpdate() == 1;
        }
    }

    @FunctionalInterface private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    private User map(ResultSet rs) throws SQLException {

        User user;

        boolean isCustomer =
                rs.getObject("customer_id") != null;

        boolean isStaff =
                rs.getObject("staff_id") != null;

        if (isCustomer && !isStaff) {

            Customer customer = new Customer();

            customer.setFullName(rs.getString("full_name"));
            customer.setPhone(rs.getString("phone"));

            user = customer;

        } else if (isStaff && !isCustomer) {

            Staff staff = new Staff();

            staff.setRole(
                    StaffRole.valueOf(rs.getString("role")));

            user = staff;

        } else {
            throw new SQLException("Invalid user type");
        }

        mapCommon(rs, user);

        return user;
    }

    static void mapCommon(ResultSet rs, User user)
            throws SQLException {

        user.setId(rs.getLong("id"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setActive(rs.getBoolean("is_active"));
        user.setAuthVersion(rs.getLong("auth_version"));
    }
}
