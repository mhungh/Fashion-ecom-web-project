package com.fashionstore.controller.admin;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.model.Staff;
import com.fashionstore.service.StaffService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.Map;

@WebServlet("/api/admin/staff")
public class AdminStaffServlet extends HttpServlet {

    private StaffService staffService;

    @Override
    public void init() throws ServletException {
        staffService = new StaffService(ServletSupport.transactionManager(getServletContext()));
    }

    private SessionUser getAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object principal = session == null ? null : session.getAttribute(SessionUser.SESSION_KEY);

        if (principal instanceof SessionUser admin && admin.role() == StaffRole.ADMIN) {
            return admin;
        }

        return null;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        SessionUser admin = getAdmin(request);

        if (admin == null) {
            ServletSupport.text(response, 403, "Admin permission required");
            return;
        }

        try {
            if (request.getParameter("staffId") == null) {
                int limit = request.getParameter("limit") == null ? 50 : Integer.parseInt(request.getParameter("limit"));
                int offset = request.getParameter("offset") == null ? 0 : Integer.parseInt(request.getParameter("offset"));
                var staffList = staffService.list(admin.userId(), limit, offset).stream()
                        .map(staff -> Map.of("id", staff.getId(), "email", staff.getEmail(),
                                "role", staff.getRole(), "active", staff.isActive())).toList();
                AdminApiSupport.json(response, staffList);
                return;
            }
            long staffId = ServletSupport.positiveLong(request, "staffId");
            Staff staff = staffService.getStaff(admin.userId(), staffId);

            String result = "ID: " + staff.getId()
                    + "\nEmail: " + staff.getEmail()
                    + "\nRole: " + staff.getRole()
                    + "\nActive: " + staff.isActive();

            ServletSupport.text(response, 200, result);
        } catch (SecurityException e) {
            ServletSupport.text(response, 403, "Admin permission required");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        SessionUser admin = getAdmin(request);

        if (admin == null) {
            ServletSupport.text(response, 403, "Admin permission required");
            return;
        }

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("create".equals(action)) {
                String email = request.getParameter("email");
                String password = request.getParameter("password");
                StaffRole role = readRole(request);

                long id = staffService.createStaff(admin.userId(), email, password, role);
                ServletSupport.text(response, 201, "Staff created: " + id);
                return;
            }

            long staffId = ServletSupport.positiveLong(request, "staffId");

            if ("updateRole".equals(action)) {
                staffService.updateRole(admin.userId(), staffId, readRole(request));
            } else if ("activate".equals(action)) {
                staffService.setActive(admin.userId(), staffId, true);
            } else if ("deactivate".equals(action)) {
                staffService.setActive(admin.userId(), staffId, false);
            } else {
                throw new IllegalArgumentException("Invalid action");
            }

            ServletSupport.text(response, 200, "Staff operation successful");
        } catch (SecurityException e) {
            ServletSupport.text(response, 403, "Admin permission required");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }

    private StaffRole readRole(HttpServletRequest request) {
        String role = request.getParameter("role");

        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }

        return StaffRole.valueOf(role);
    }
}
