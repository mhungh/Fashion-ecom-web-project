
package com.fashionstore.service;

import com.fashionstore.dao.StaffDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.model.Staff;
import com.fashionstore.util.PasswordUtil;
import com.fashionstore.util.TransactionManager;

import java.sql.Connection;
import java.sql.SQLException;

import java.util.List;

public class StaffService {

    private final TransactionManager transactionManager;
    private final StaffDAO staffDAO = new StaffDAO();
    private final UserDAO userDAO = new UserDAO();

    public StaffService(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public long createStaff(long adminId, String email, String password, StaffRole role) {
        String normalizedEmail = AuthService.normalizeEmail(email);
        AuthService.validatePassword(password);

        if (role == null) {
            throw new IllegalArgumentException("Cần chọn vai trò");
        }

        Staff staff = new Staff();
        staff.setEmail(normalizedEmail);
        staff.setPasswordHash(PasswordUtil.hashPassword(password));
        staff.setRole(role);
        staff.setActive(true);

        return transactionManager.inTransaction(c -> {
            staffDAO.lockAdministration(c);
            requireAdmin(c, adminId);
            return insertStaff(c, staff);
        });
    }

    /** Offline provisioning only; no servlet calls this method. Refuses even an inactive existing ADMIN. */
    public long bootstrapFirstAdmin(String email,String password) {
        String normalizedEmail=AuthService.normalizeEmail(email);
        AuthService.validatePassword(password);
        Staff staff=new Staff();
        staff.setEmail(normalizedEmail);
        staff.setPasswordHash(PasswordUtil.hashPassword(password));
        staff.setRole(StaffRole.ADMIN);
        staff.setActive(true);
        return transactionManager.inTransaction(c->{
            staffDAO.lockAdministration(c);
            if(staffDAO.hasAdmin(c))throw new IllegalStateException("An ADMIN already exists; bootstrap is disabled");
            return insertStaff(c,staff);
        });
    }

    private long insertStaff(Connection c,Staff staff) throws SQLException {
        if(userDAO.findByEmail(c,staff.getEmail())!=null)throw new IllegalArgumentException("Email đã được đăng ký");
        long id;
        try { id=userDAO.insert(c,staff); }
        catch(SQLException e) {
            if("23505".equals(e.getSQLState()))throw new IllegalArgumentException("Email đã được đăng ký");
            throw e;
        }
        staff.setId(id);
        staffDAO.insert(c,staff);
        return id;
    }

    public List<Staff> list(long adminId, int limit, int offset) {
        if (limit < 1 || limit > 100 || offset < 0) {
            throw new IllegalArgumentException("Số trang không hợp lệ");
        }
        return transactionManager.inTransaction(c -> {
            StaffService.requireAdmin(c, adminId);
            return staffDAO.findAll(c, limit, offset);
        });
    }

    public Staff getStaff(long adminId, long staffId) {
        return transactionManager.inTransaction(c -> {
            requireAdmin(c, adminId);

            Staff staff = staffDAO.findById(c, staffId);

            if (staff == null) {
                throw new IllegalArgumentException("Không tìm thấy nhân viên");
            }

            staff.setPasswordHash(null);
            return staff;
        });
    }

    public void updateRole(long adminId, long staffId, StaffRole role) {
        if (role == null || adminId == staffId) {
            throw new IllegalArgumentException("Không đổi được vai trò này");
        }

        transactionManager.inTransaction(c -> {
            staffDAO.lockAdministration(c);
            requireAdmin(c, adminId);

            if (!staffDAO.updateRole(c, staffId, role)) {
                throw new IllegalArgumentException("Không tìm thấy nhân viên");
            }

            return null;
        });
    }

    public void setActive(long adminId, long staffId, boolean active) {
        if (adminId == staffId) {
            throw new IllegalArgumentException("Không tự khóa tài khoản của mình được");
        }

        transactionManager.inTransaction(c -> {
            staffDAO.lockAdministration(c);
            requireAdmin(c, adminId);

            if (staffDAO.findById(c, staffId) == null) {
                throw new IllegalArgumentException("Không tìm thấy nhân viên");
            }

            if (!userDAO.updateActive(c, staffId, active)) {
                throw new IllegalStateException("Cannot update staff status");
            }

            return null;
        });
    }

    static void requireAdmin(Connection c, long adminId) throws SQLException {
        Staff admin = new StaffDAO().findByIdForShare(c, adminId);

        if (admin == null || !admin.isActive() || admin.getRole() != StaffRole.ADMIN) {
            throw new SecurityException("Cần quyền quản trị viên");
        }
    }
}
