package com.fashionstore.service;

import com.fashionstore.dao.CustomerDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.model.Customer;
import com.fashionstore.util.TransactionManager;

public class CustomerService {

    private final TransactionManager transactionManager;
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final UserDAO userDAO = new UserDAO();

    public CustomerService(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public Customer getCustomer(long customerId) {
        return transactionManager.inTransaction(c -> {
            Customer customer = customerDAO.findById(c, customerId);

            if (customer == null || !customer.isActive()) {
                throw new IllegalArgumentException("Customer not found or inactive");
            }

            customer.setPasswordHash(null);
            return customer;
        });
    }

    public void updateProfile(long customerId, String fullName, String phone) {
        if (fullName == null || fullName.isBlank() || fullName.trim().length() > 150) {
            throw new IllegalArgumentException("Invalid full name");
        }

        if (phone != null && phone.trim().length() > 30) {
            throw new IllegalArgumentException("Invalid phone");
        }

        transactionManager.inTransaction(c -> {
            Customer customer = customerDAO.findById(c, customerId);

            if (customer == null || !customer.isActive()) {
                throw new IllegalArgumentException("Customer not found or inactive");
            }

            customer.setFullName(fullName.trim());
            customer.setPhone(phone == null ? null : phone.trim());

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
                throw new IllegalArgumentException("Customer not found");
            }

            if (!userDAO.updateActive(c, customerId, active)) {
                throw new IllegalStateException("Cannot update customer status");
            }

            return null;
        });
    }
}
