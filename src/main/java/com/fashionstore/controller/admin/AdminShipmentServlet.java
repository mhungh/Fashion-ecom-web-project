// Gói admin tiếp nhận yêu cầu HTTP của nhân viên.
package com.fashionstore.controller.admin;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.dto.SessionUser;
import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.service.*;
import com.fashionstore.controller.ServletSupport;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

// Tomcat chuyển yêu cầu tại /api/admin/shipments đến servlet này.
@WebServlet("/api/admin/shipments")
// API quản trị dùng để tạo vận đơn và ghi nhận các bước giao hàng.
public final class AdminShipmentServlet extends HttpServlet {
    // Dịch vụ điều phối thao tác đơn, vận đơn và kho.
    private ShipmentService service;
    // Tomcat gọi một lần để chuẩn bị dịch vụ trước khi nhận yêu cầu.
    @Override public void init() throws ServletException {
        // Dùng chung bộ quản lý giao dịch đã đăng ký khi khởi động.
        service = StaffServices.shipments(ServletSupport.transactionManager(getServletContext()));
    }
    // GET đọc dữ liệu để trả về cho người dùng.
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Yêu cầu có nhân viên đã được filter xác minh.
        AdminApiSupport.actor(req);
        // Trả tối đa 50 vận đơn mới cập nhật.
        AdminApiSupport.json(resp, service.list(50));
    }
    // POST xử lý yêu cầu thay đổi dữ liệu sau các bước kiểm tra của filter.
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Lấy nhân viên đã xác thực để ghi nhận người thao tác.
        SessionUser actor = AdminApiSupport.actor(req);
        // Đọc dữ liệu JSON vào bản ghi Command.
        Command body = AdminApiSupport.body(req, Command.class);
        // Chọn hành động theo action. Giá trị null chuyển thành chuỗi rỗng để báo lỗi rõ ràng.
        Object result = switch (body.action() == null ? "" : body.action()) {
            // Tạo vận đơn bằng ID đơn hàng, hãng vận chuyển và mã theo dõi.
            case "create" -> service.create(body.orderId(), body.carrier(), body.trackingNumber());
            // Khi đổi trạng thái dùng ID vận đơn, khác với ID đơn hàng lúc tạo.
            case "transition" -> service.transition(body.shipmentId(), body.target(),
                    // Ghi nhận đúng nhân viên từ phiên và lý do được gửi lên.
                    actor.staffId(), body.reason());
            // Từ chối thao tác ngoài create và transition.
            default -> throw new ValidationException("Thao tác vận đơn không hợp lệ");
        };
        // Trả vận đơn sau khi giao dịch hoàn tất.
        AdminApiSupport.json(resp, result);
    }
    // Hai thao tác cùng dùng cấu trúc này. action xác định nhóm trường cần dùng.
    public record Command(String action, long orderId, long shipmentId, String carrier,
                          String trackingNumber, ShipmentStatus target, String reason) {}
}
