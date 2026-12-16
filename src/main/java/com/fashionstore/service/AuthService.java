
package com.fashionstore.service;

import com.fashionstore.dao.UserDAO;
import com.fashionstore.dao.CustomerDAO;
import com.fashionstore.model.User;
import com.fashionstore.model.Customer;
import com.fashionstore.util.PasswordUtil;
import com.fashionstore.util.TransactionManager;

import java.sql.SQLException;
import java.util.Locale;

public class AuthService {

    private final TransactionManager transactionManager;
    private final UserDAO userDAO = new UserDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();

    public AuthService(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public long register(String email, String password, String fullName, String phone) {
        String normalizedEmail = normalizeEmail(email);
        validatePassword(password);

        if (fullName == null || fullName.isBlank() || fullName.trim().length() > 150) {
            throw new IllegalArgumentException("Invalid full name");
        }

        if (phone != null && phone.trim().length() > 30) {
            throw new IllegalArgumentException("Invalid phone");
        }

        Customer customer = new Customer();
        customer.setEmail(normalizedEmail);
        customer.setPasswordHash(PasswordUtil.hashPassword(password));
        customer.setFullName(fullName.trim());
        customer.setPhone(phone == null ? null : phone.trim());
        customer.setActive(true);

        return transactionManager.inTransaction(c -> {
            if (userDAO.findByEmail(c, normalizedEmail) != null) {
                throw new IllegalArgumentException("Email already registered");
            }

            long id;

            try {
                id = userDAO.insert(c, customer);
            } catch (SQLException e) {
                if ("23505".equals(e.getSQLState())) {
                    throw new IllegalArgumentException("Email already registered");
                }
                throw e;
            }

            customer.setId(id);
            customerDAO.insert(c, customer);

            return id;
        });
    }

    public User login(String email, String password) {
        String normalizedEmail = normalizeEmail(email);

        if (password == null || password.length() > 128) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        User user = transactionManager.inTransaction(c -> userDAO.findByEmail(c, normalizedEmail));

        if (user == null || !user.isActive() || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        user.setPasswordHash(null);
        return user;
    }

    public void changePassword(long userId, String email, String oldPassword, String newPassword) {
        String normalizedEmail = normalizeEmail(email);
        validatePassword(newPassword);

        transactionManager.inTransaction(c -> {
            User user = userDAO.findByEmail(c, normalizedEmail);

            if (user == null || user.getId() != userId || !user.isActive()) {
                throw new IllegalArgumentException("Invalid user");
            }

            if (oldPassword == null || oldPassword.length() > 128
                    || !PasswordUtil.verifyPassword(oldPassword, user.getPasswordHash())) {
                throw new IllegalArgumentException("Incorrect current password");
            }

            String newHash = PasswordUtil.hashPassword(newPassword);

            if (!userDAO.updatePassword(c, userId, user.getPasswordHash(), newHash)) {
                throw new IllegalArgumentException("Password or account status changed. Please try again.");
            }

            return null;
        });
    }

    static String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("Email is required");
        }

        String normalized = email.trim().toLowerCase(Locale.ROOT);

        if (normalized.length() > 255 || !normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Invalid email");
        }

        return normalized;
    }

    static void validatePassword(String password) {
        if (password == null || password.length() < 15 || password.length() > 128) {
            throw new IllegalArgumentException("Password must contain 15 to 128 characters");
        }
    }
}
