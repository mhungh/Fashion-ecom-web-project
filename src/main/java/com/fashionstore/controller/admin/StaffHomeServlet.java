package com.fashionstore.controller.admin;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.service.StaffDashboardService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;

/** Trang chủ quản trị: số việc đang chờ và lối vào từng chức năng. */
@WebServlet("/api/admin/home")
public final class StaffHomeServlet extends HttpServlet {
    private StaffDashboardService dashboard;

    @Override public void init() throws ServletException {
        dashboard = new StaffDashboardService(ServletSupport.transactionManager(getServletContext()));
    }

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        request.setAttribute("summary", dashboard.summary());
        // Doanh thu và bán chạy chỉ dành cho quản trị viên; thống kê đơn thêm nhân viên bán hàng.
        StaffRole role = AdminApiSupport.actor(request).role();
        if (role == StaffRole.ADMIN) {
            request.setAttribute("revenue", dashboard.revenue());
            var days = dashboard.revenueByDay();
            request.setAttribute("days", days);
            request.setAttribute("peak", days.stream().map(d -> d.amount()).reduce(BigDecimal.ZERO, BigDecimal::max));
            request.setAttribute("topProducts", dashboard.topProducts());
        }
        if (role != StaffRole.INVENTORY_STAFF) request.setAttribute("statusCounts", dashboard.ordersByStatus());
        AdminApiSupport.view(request, response, "home.jsp");
    }
}
