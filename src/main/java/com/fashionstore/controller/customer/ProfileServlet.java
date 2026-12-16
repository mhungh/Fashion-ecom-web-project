package com.fashionstore.controller.customer;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.model.Customer;
import com.fashionstore.service.CustomerService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/customer/profile")
public class ProfileServlet extends HttpServlet {

    private CustomerService customerService;

    @Override
    public void init() throws ServletException {
        customerService = new CustomerService(ServletSupport.transactionManager(getServletContext()));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        long customerId = AuthServletSupport.getCustomerId(request);

        if (customerId == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        try {
            Customer customer = customerService.getCustomer(customerId);
            String result = "Full name: " + customer.getFullName()
                    + "\nEmail: " + customer.getEmail()
                    + "\nPhone: " + customer.getPhone();

            ServletSupport.text(response, 200, result);
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        long customerId = AuthServletSupport.getCustomerId(request);

        if (customerId == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        String fullName = request.getParameter("fullName");
        String phone = request.getParameter("phone");

        try {
            customerService.updateProfile(customerId, fullName, phone);
            ServletSupport.text(response, 200, "Profile updated successfully");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }
}
