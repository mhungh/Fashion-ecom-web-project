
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
    // Dummy verification for non-existent accounts; avoids cheap fast path for valid-format unknown emails.
    private static final class DummyHash {
        private static final String VALUE = PasswordUtil.hashPassword(java.util.UUID.randomUUID().toString());
    }

    public AuthService(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public long register(String email, String password, String fullName, String phone) {
        String normalizedEmail = normalizeEmail(email);
        validatePassword(password);

        String name=AccountValidation.required(fullName,150,"Họ tên");
        String telephone=AccountValidation.phone(phone);

        Customer customer = new Customer();
        customer.setEmail(normalizedEmail);
        customer.setPasswordHash(PasswordUtil.hashPassword(password));
        customer.setFullName(name);
        customer.setPhone(telephone);
        customer.setActive(true);

        return transactionManager.inTransaction(c -> {
            if (userDAO.findByEmail(c, normalizedEmail) != null) {
                throw new IllegalArgumentException("Email đã được đăng ký");
            }

            long id;

            try {
                id = userDAO.insert(c, customer);
            } catch (SQLException e) {
                if ("23505".equals(e.getSQLState())) {
                    throw new IllegalArgumentException("Email đã được đăng ký");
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
            throw new IllegalArgumentException("Email hoặc mật khẩu không đúng");
        }

        User user = transactionManager.inTransaction(c -> userDAO.findByEmail(c, normalizedEmail));

        boolean passwordMatches=PasswordUtil.verifyPassword(password,user==null?DummyHash.VALUE:user.getPasswordHash());
        if (user == null || !user.isActive() || !passwordMatches) {
            throw new IllegalArgumentException("Email hoặc mật khẩu không đúng");
        }

        user.setPasswordHash(null);
        return user;
    }

    public void changePassword(long userId, String email, String oldPassword, String newPassword) {
        changePasswordInternal(userId, normalizeEmail(email), oldPassword, newPassword);
    }

    public void changePassword(long userId,String oldPassword,String newPassword) {
        changePasswordInternal(userId,null,oldPassword,newPassword);
    }

    private void changePasswordInternal(long userId,String expectedEmail,String oldPassword,String newPassword) {
        validatePassword(newPassword);
        if(newPassword.equals(oldPassword))throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu cũ");

        transactionManager.inTransaction(c -> {
            User user = userDAO.findById(c,userId);

            if (user == null || user.getId() != userId || !user.isActive() || (expectedEmail!=null && !expectedEmail.equals(normalizeEmail(user.getEmail())))) {
                throw new IllegalArgumentException("Tài khoản không hợp lệ");
            }

            if (oldPassword == null || oldPassword.length() > 128
                    || !PasswordUtil.verifyPassword(oldPassword, user.getPasswordHash())) {
                throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
            }

            String newHash = PasswordUtil.hashPassword(newPassword);

            if (!userDAO.updatePassword(c, userId, user.getPasswordHash(), newHash)) {
                throw new IllegalArgumentException("Mật khẩu hoặc trạng thái tài khoản vừa thay đổi, hãy thử lại.");
            }

            return null;
        });
    }

    static String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("Cần nhập email");
        }

        String normalized = email.trim().toLowerCase(Locale.ROOT);

        if (normalized.length() > 255 || normalized.codePoints().anyMatch(Character::isISOControl) || !normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Email không hợp lệ");
        }

        return normalized;
    }

    static void validatePassword(String password) {
        if (password == null || password.length() < 15 || password.length() > 128 || password.isBlank()) {
            throw new IllegalArgumentException("Mật khẩu phải từ 15 đến 128 ký tự");
        }
    }
}
