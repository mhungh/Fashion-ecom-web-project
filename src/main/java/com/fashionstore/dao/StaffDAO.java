
package com.fashionstore.dao;

import com.fashionstore.model.Staff;
import com.fashionstore.enums.StaffRole;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StaffDAO {

    public void insert(Connection c, Staff staff)
            throws SQLException {

        String sql = """
                INSERT INTO staff(user_id, role)
                VALUES (?, ?)
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, staff.getId());
            ps.setString(2, staff.getRole().name());

            ps.executeUpdate();
        }
    }

    public Staff findById(Connection c, long id)
            throws SQLException {

        return find(c,id,false);
    }

    public Staff findByIdForShare(Connection c,long id) throws SQLException {
        return find(c,id,true);
    }

    private Staff find(Connection c,long id,boolean lock) throws SQLException {
        String sql = """
                SELECT u.id, u.email, u.password_hash,
                       u.is_active, u.auth_version, s.role
                FROM users u
                JOIN staff s ON u.id = s.user_id
                WHERE u.id = ?
                """ + (lock ? " FOR SHARE OF u,s" : "");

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

    /** Serialize staff lifecycle operations including first-admin provisioning. */
    public void lockAdministration(Connection c) throws SQLException {
        try (PreparedStatement s=c.prepareStatement("SELECT pg_advisory_xact_lock(427391,4)")) {
            s.execute();
        }
    }

    public boolean hasAdmin(Connection c) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT EXISTS(SELECT 1 FROM staff WHERE role='ADMIN')");
            ResultSet r=s.executeQuery()) { r.next(); return r.getBoolean(1); }
    }

    public boolean updateRole(Connection c, long id,
                              StaffRole role)
            throws SQLException {

        String sql = """
                UPDATE staff
                SET role = ?
                WHERE user_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, role.name());
            ps.setLong(2, id);

            return ps.executeUpdate() == 1;
        }
    }

    public List<Staff> findAll(Connection c, int limit, int offset) throws SQLException {
        String sql = """
                SELECT u.id, u.email, u.is_active, cu.role
                FROM users u JOIN staff cu ON u.id = cu.user_id
                ORDER BY u.id LIMIT ? OFFSET ?
                """;
        List<Staff> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Staff item = new Staff();
                    item.setId(rs.getLong("id"));
                    item.setEmail(rs.getString("email"));
                    item.setActive(rs.getBoolean("is_active"));
                    item.setRole(StaffRole.valueOf(rs.getString("role")));
                    result.add(item);
                }
            }
        }
        return result;
    }

    private Staff map(ResultSet rs) throws SQLException {

        Staff staff = new Staff();

        UserDAO.mapCommon(rs, staff);

        staff.setRole(
                StaffRole.valueOf(rs.getString("role")));

        return staff;
    }
}
