
package com.fashionstore.controller.auth;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.dto.CustomerSession;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.model.Customer;
import com.fashionstore.model.Staff;
import com.fashionstore.model.User;
import com.fashionstore.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/auth/login")
public class LoginServlet extends HttpServlet {

    private AuthService authService;

    @Override
    public void init() throws ServletException {
        authService = new AuthService(ServletSupport.transactionManager(getServletContext()));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        ServletSupport.text(response, 200, AuthServletSupport.getCsrfToken(request));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        try {
            User user = authService.login(email, password);

            HttpSession oldSession = request.getSession(false);

            if (oldSession != null) {
                oldSession.invalidate();
            }

            HttpSession session = request.getSession(true);
            session.setMaxInactiveInterval(30 * 60);
            session.setAttribute(SessionUser.CSRF_KEY, AuthServletSupport.createCsrfToken());

            if (user instanceof Customer customer) {
                CustomerSession principal = new CustomerSession(customer.getId(), customer.getEmail(), customer.getFullName());
                session.setAttribute(CustomerSession.SESSION_KEY, principal);
                ServletSupport.text(response, 200, "Customer login successful");
            } else if (user instanceof Staff staff) {
                SessionUser principal = new SessionUser(staff.getId(), staff.getId(), staff.getRole());
                session.setAttribute(SessionUser.SESSION_KEY, principal);
                ServletSupport.text(response, 200, "Staff login successful");
            }

        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 401, "Invalid email or password");
        }
    }
}

