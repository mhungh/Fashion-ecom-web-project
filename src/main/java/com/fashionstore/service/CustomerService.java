package com.fashionstore.service;

import com.fashionstore.dao.CustomerDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.model.Customer;
import com.fashionstore.util.TransactionManager;

import java.util.List;

public class CustomerService {

    private final TransactionManager transactionManager;
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final UserDAO userDAO = new UserDAO();

    public CustomerService(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public List<Customer> list(long adminId, int limit, int offset) {
        if (limit < 1 || limit > 100 || offset < 0) {
            throw new IllegalArgumentException("Số trang không hợp lệ");
        }
        return transactionManager.inTransaction(c -> {
            StaffService.requireAdmin(c, adminId);
            return customerDAO.findAll(c, limit, offset);
        });
    }

    public Customer getCustomer(long customerId) {
        return transactionManager.inTransaction(c -> {
            Customer customer = customerDAO.findById(c, customerId);

            if (customer == null || !customer.isActive()) {
                throw new IllegalArgumentException("Không tìm thấy khách hàng hoặc tài khoản đã khóa");
            }

            customer.setPasswordHash(null);
            return customer;
        });
    }

    public void updateProfile(long customerId, String fullName, String phone) {
        String name=AccountValidation.required(fullName,150,"Họ tên");
        String telephone=AccountValidation.phone(phone);

        transactionManager.inTransaction(c -> {
            if (!customerDAO.lockActiveCustomer(c, customerId))
                throw new IllegalArgumentException("Không tìm thấy khách hàng hoặc tài khoản đã khóa");
            Customer customer = customerDAO.findById(c, customerId);

            customer.setFullName(name);
            customer.setPhone(telephone);

            if (!customerDAO.update(c, customer)) {
                throw new IllegalStateException("Cannot update customer");
            }

            return null;
        });
    }

    public void setActive(long adminId, long customerId, boolean active) {
        transactionManager.inTransaction(c -> {
            StaffService.requireAdmin(c, adminId);

            Customer customer = customerDAO.findById(c, customerId);

            if (customer == null) {
                throw new IllegalArgumentException("Không tìm thấy khách hàng");
            }

            if (!userDAO.updateActive(c, customerId, active)) {
                throw new IllegalStateException("Cannot update customer status");
            }

            return null;
        });
    }
}
