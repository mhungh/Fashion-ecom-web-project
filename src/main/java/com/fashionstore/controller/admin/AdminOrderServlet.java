// Gói admin tiếp nhận yêu cầu HTTP của nhân viên.
package com.fashionstore.controller.admin;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.dto.*;
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.service.*;
import com.fashionstore.controller.CatalogHttp;
import com.fashionstore.controller.ServletSupport;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

// Tomcat chuyển yêu cầu tại /api/admin/orders đến servlet này.
@WebServlet("/api/admin/orders")
// API quản trị đọc và chuyển trạng thái đơn hàng.
public final class AdminOrderServlet extends HttpServlet {
    // Giao các quy tắc nghiệp vụ cho OrderService.
    private OrderService service;
    // Tomcat gọi một lần để chuẩn bị dịch vụ trước khi nhận yêu cầu.
    @Override public void init() throws ServletException {
        // Dùng chung bộ quản lý giao dịch đã đăng ký khi khởi động.
        service = StaffServices.orders(ServletSupport.transactionManager(getServletContext()));
    }
    // GET đọc dữ liệu để trả về cho người dùng.
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Yêu cầu có nhân viên đã được filter xác minh.
        AdminApiSupport.actor(req);
        // Có id thì trả chi tiết đơn đó, không có thì trả các đơn gần đây theo limit.
        Long id = CatalogHttp.optionalId(req, "id");
        if (id != null) AdminApiSupport.json(resp, service.get(id));
        // Có page thì tìm kiếm và phân trang, không có thì giữ cách trả mảng như trước.
        else if (req.getParameter("page") != null) AdminApiSupport.json(resp, service.search(new OrderFilter(
                AdminApiSupport.option(req, "status", OrderStatus.class), req.getParameter("q"),
                AdminApiSupport.option(req, "todo", OrderFilter.Todo.class)), CatalogHttp.integer(req, "page", 1), 20));
        else AdminApiSupport.json(resp, service.list(CatalogHttp.integer(req, "limit", 50)));
    }
    // POST xử lý yêu cầu thay đổi dữ liệu sau các bước kiểm tra của filter.
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Lấy nhân viên đã xác thực để ghi nhận người thao tác.
        SessionUser actor = AdminApiSupport.actor(req);
        // Ánh xạ JSON thành yêu cầu chuyển trạng thái.
        Transition body = AdminApiSupport.body(req, Transition.class);
        // Truyền mã đơn và trạng thái đích cho service.
        AdminApiSupport.json(resp, service.transition(body.orderId(), body.target(),
                // Người thao tác lấy từ phiên, lý do lấy từ nội dung yêu cầu.
                actor.staffId(), body.reason()));
    }
    // Cấu trúc JSON cần gửi để thay đổi một đơn.
    public record Transition(long orderId, OrderStatus target, String reason) {}
}
