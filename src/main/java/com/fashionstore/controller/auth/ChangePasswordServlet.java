
package com.fashionstore.controller.auth;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/auth/change-password")
public class ChangePasswordServlet extends HttpServlet {

    private AuthService authService;

    @Override
    public void init() throws ServletException {
        authService = new AuthService(ServletSupport.transactionManager(getServletContext()));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        request.setCharacterEncoding("UTF-8");

        long userId = AuthServletSupport.getUserId(request);

        if (userId == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        String email = request.getParameter("email");
        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");

        try {
            authService.changePassword(userId, email, oldPassword, newPassword);

            request.getSession(false).invalidate();
            ServletSupport.text(response, 200, "Password changed. Please login again.");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }
}

