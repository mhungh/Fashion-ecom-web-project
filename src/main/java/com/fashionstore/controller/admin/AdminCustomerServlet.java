package com.fashionstore.controller.admin;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.service.CustomerService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/api/admin/customers")
public class AdminCustomerServlet extends HttpServlet {

    private CustomerService customerService;

    @Override
    public void init() throws ServletException {
        customerService = new CustomerService(ServletSupport.transactionManager(getServletContext()));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        SessionUser admin = AdminApiSupport.actor(request);
        if (admin.role() != StaffRole.ADMIN) {
            ServletSupport.text(response, 403, "Admin permission required");
            return;
        }
        try {
            int limit = request.getParameter("limit") == null ? 50 : Integer.parseInt(request.getParameter("limit"));
            int offset = request.getParameter("offset") == null ? 0 : Integer.parseInt(request.getParameter("offset"));
            var customers = customerService.list(admin.userId(), limit, offset).stream().map(customer -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", customer.getId());
                row.put("email", customer.getEmail());
                row.put("fullName", customer.getFullName());
                row.put("phone", customer.getPhone());
                row.put("active", customer.isActive());
                return row;
            }).toList();
            AdminApiSupport.json(response, customers);
        } catch (SecurityException e) {
            ServletSupport.text(response, 403, "Admin permission required");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, "Invalid pagination");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        Object principal = session == null ? null : session.getAttribute(SessionUser.SESSION_KEY);

        if (!(principal instanceof SessionUser admin) || admin.role() != StaffRole.ADMIN) {
            ServletSupport.text(response, 403, "Admin permission required");
            return;
        }

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        try {
            long customerId = ServletSupport.positiveLong(request, "customerId");
            String action = request.getParameter("action");

            if ("activate".equals(action)) {
                customerService.setActive(admin.userId(), customerId, true);
            } else if ("deactivate".equals(action)) {
                customerService.setActive(admin.userId(), customerId, false);
            } else {
                throw new IllegalArgumentException("Invalid action");
            }

            ServletSupport.text(response, 200, "Customer status updated");
        } catch (SecurityException e) {
            ServletSupport.text(response, 403, "Admin permission required");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }
}
