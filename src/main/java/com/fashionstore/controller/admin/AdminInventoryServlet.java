// Gói admin tiếp nhận yêu cầu HTTP của nhân viên.
package com.fashionstore.controller.admin;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.StaffServices;
import com.fashionstore.controller.ServletSupport;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;

// Tomcat chuyển yêu cầu tại /api/admin/inventory đến servlet này.
@WebServlet("/api/admin/inventory")
// API JSON cho danh sách tồn và thao tác điều chỉnh của nhân viên.
public final class AdminInventoryServlet extends HttpServlet {
    // Giữ dịch vụ kho dùng chung, không lưu dữ liệu riêng của từng request.
    private InventoryService service;
    // Tomcat gọi một lần để chuẩn bị dịch vụ trước khi nhận yêu cầu.
    @Override public void init() throws ServletException {
        // Tạo dịch vụ với DAO kho và bộ quản lý giao dịch của ứng dụng.
        service = StaffServices.inventory(ServletSupport.transactionManager(getServletContext()));
    }
    // GET đọc dữ liệu để trả về cho người dùng.
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Yêu cầu có nhân viên đã được filter xác minh.
        AdminApiSupport.actor(req);
        // Trả danh sách tồn để giao diện hiển thị theo SKU.
        AdminApiSupport.json(resp, service.list());
    }
    // POST xử lý yêu cầu thay đổi dữ liệu sau các bước kiểm tra của filter.
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Yêu cầu có nhân viên đã được filter xác minh.
        var actor = AdminApiSupport.actor(req);
        // Jackson đọc dữ liệu gửi lên và tạo đối tượng Adjustment.
        Adjustment body = AdminApiSupport.body(req, Adjustment.class);
        // Cộng delta vào tồn của biến thể rồi trả số lượng mới cho trình duyệt.
        AdminApiSupport.json(resp, service.adjust(body.requestId(), body.variantId(), body.delta(),
                // Người chỉnh lấy từ phiên đăng nhập, không lấy từ dữ liệu gửi lên.
                actor.staffId(), body.reason()));
    }
    // requestId chống xử lý lặp khi gửi lại. variantId chọn dòng kho, delta là mức tăng hoặc giảm chứ không phải số cuối.
    public record Adjustment(UUID requestId, long variantId, int delta, String reason) {}
}
