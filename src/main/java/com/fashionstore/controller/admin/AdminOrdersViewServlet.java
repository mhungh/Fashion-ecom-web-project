package com.fashionstore.controller.admin;

// Các lớp Servlet của Tomcat.
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/** A protected HTML shell; all staff operations use the existing JSON APIs. */
// Địa chỉ trang đơn hàng của nhân viên.
@WebServlet("/api/admin/orders/view")
// Servlet chỉ mở khung HTML, dữ liệu do JavaScript gọi API JSON.
public final class AdminOrdersViewServlet extends HttpServlet {
    // Ghi đè phương thức xử lý GET.
    @Override
    // request chứa yêu cầu, response để trả về trình duyệt.
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        // Gắn vai trò, mã CSRF rồi forward sang orders.jsp.
        AdminApiSupport.view(request, response, "commerce/orders.jsp");
    }
}
