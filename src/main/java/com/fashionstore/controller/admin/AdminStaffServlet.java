package com.fashionstore.controller.admin;

import com.fashionstore.controller.CatalogHttp;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.exception.ForbiddenException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Staff;
import com.fashionstore.service.StaffService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.Map;
import java.util.function.Supplier;

@WebServlet("/api/admin/staff")
public class AdminStaffServlet extends HttpServlet {

    private StaffService staffService;

    @Override
    public void init() throws ServletException {
        staffService = new StaffService(ServletSupport.transactionManager(getServletContext()));
    }

    // AuthorizationFilter đã giới hạn đường dẫn này cho ADMIN, CsrfFilter đã kiểm tra mã CSRF của POST.
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long adminId = AdminApiSupport.actor(request).userId();
        Object result = call(() -> {
            if (request.getParameter("staffId") != null)
                return row(staffService.getStaff(adminId, ServletSupport.positiveLong(request, "staffId")));
            return staffService.list(adminId, CatalogHttp.integer(request, "limit", 50),
                    CatalogHttp.integer(request, "offset", 0)).stream().map(this::row).toList();
        });
        AdminApiSupport.json(response, result);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        long adminId = AdminApiSupport.actor(request).userId();
        String action = request.getParameter("action");
        long id = call(() -> {
            if ("create".equals(action))
                return staffService.createStaff(adminId, request.getParameter("email"),
                        request.getParameter("password"), readRole(request));
            long staffId = ServletSupport.positiveLong(request, "staffId");
            switch (action == null ? "" : action) {
                case "updateRole" -> staffService.updateRole(adminId, staffId, readRole(request));
                case "activate" -> staffService.setActive(adminId, staffId, true);
                case "deactivate" -> staffService.setActive(adminId, staffId, false);
                default -> throw new ValidationException("Thao tác không hợp lệ");
            }
            return staffId;
        });
        if ("create".equals(action)) response.setStatus(HttpServletResponse.SC_CREATED);
        AdminApiSupport.json(response, Map.of("id", id));
    }

    // Không trả passwordHash ra ngoài.
    private Map<String, Object> row(Staff staff) {
        return Map.of("id", staff.getId(), "email", staff.getEmail(), "role", staff.getRole(), "active", staff.isActive());
    }

    // StaffService báo lỗi bằng ngoại lệ chuẩn của Java. Đổi sang BusinessException để filter trả JSON kèm lý do.
    private static <T> T call(Supplier<T> work) {
        try {
            return work.get();
        } catch (SecurityException e) {
            throw new ForbiddenException("Cần quyền quản trị viên");
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
    }

    private StaffRole readRole(HttpServletRequest request) {
        String role = request.getParameter("role");

        if (role == null) {
            throw new IllegalArgumentException("Cần chọn vai trò");
        }

        return StaffRole.valueOf(role);
    }
}
