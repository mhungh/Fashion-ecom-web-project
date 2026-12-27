package com.fashionstore.controller.admin;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.service.StaffDashboardService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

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
        AdminApiSupport.view(request, response, "home.jsp");
    }
}
