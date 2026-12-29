// Gói servlet cho khu vực khách hàng.
package com.fashionstore.controller.customer;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.exception.BusinessException;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.StaffServices;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Trang "Đơn của tôi": GET xem danh sách, POST hủy một đơn.
@WebServlet("/customer/orders")
public final class CustomerOrderServlet extends HttpServlet {
    // Dịch vụ đơn hàng dùng chung cho mọi request.
    private OrderService service;

    // Tomcat gọi một lần khi nạp servlet.
    @Override public void init() throws ServletException {
        service = StaffServices.orders(ServletSupport.transactionManager(getServletContext()));
    }

    // Hiện các đơn của khách đang đăng nhập.
    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        // Mã khách lấy từ phiên.
        long customer = AuthServletSupport.getCustomerId(request);
        if (customer == 0) { ServletSupport.text(response, 401, "Authentication required"); return; }
        request.setAttribute("orders", service.listForCustomer(customer));
        request.getRequestDispatcher("/WEB-INF/views/customer/orders.jsp").forward(request, response);
    }

    // Hủy đơn rồi chuyển trang (Post/Redirect/Get) để tải lại không gửi form lần nữa.
    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        long customer = AuthServletSupport.getCustomerId(request);
        if (customer == 0) { ServletSupport.text(response, 401, "Authentication required"); return; }
        // Chặn form giả mạo từ trang khác.
        if (!AuthServletSupport.validCsrf(request)) { ServletSupport.text(response, 403, "Invalid CSRF token"); return; }
        long id;
        try { id = ServletSupport.positiveLong(request, "id"); }
        catch (IllegalArgumentException e) { ServletSupport.errorPage(request, response, 400, "Mã đơn hàng không hợp lệ."); return; }
        String result = "cancelled";
        try {
            service.cancelByCustomer(id, customer, request.getParameter("reason"));
        } catch (BusinessException e) {
            // Không phải đơn của mình thì báo 404, còn lại là đơn không còn hủy được.
            if (e.status() == 404) { ServletSupport.errorPage(request, response, 404, "Không tìm thấy đơn hàng."); return; }
            result = "failed";
        }
        ServletSupport.redirect(request, response, "/customer/checkout-result?id=" + id + "&" + result + "=1");
    }
}
