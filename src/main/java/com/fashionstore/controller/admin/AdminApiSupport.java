// Gói admin tiếp nhận yêu cầu HTTP của nhân viên.
package com.fashionstore.controller.admin;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat, Jackson để xử lý JSON.
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fashionstore.controller.CatalogHttp;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.exception.ForbiddenException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;

// Tiện ích chung của các servlet quản trị.
final class AdminApiSupport {
    // Đăng ký JavaTimeModule để Jackson xử lý các kiểu thời gian như OffsetDateTime.
    static final ObjectMapper JSON = new ObjectMapper().registerModule(new JavaTimeModule());
    // Chặn tạo đối tượng vì các hàm đều là static.
    private AdminApiSupport() {}
    // Xác định nhân viên thực sự đang thao tác.
    static SessionUser actor(HttpServletRequest request) {
        // The AuthenticationFilter is the single source of the verified staff principal.
        // Đọc thuộc tính do AuthenticationFilter đặt trên request sau khi xác minh phiên.
        Object value = request.getAttribute(SessionUser.SESSION_KEY);
        // Kiểm tra đúng kiểu SessionUser rồi mới dùng biến user. Thiếu thì trả 403.
        if (!(value instanceof SessionUser user)) throw new ForbiddenException("Trusted staff session required");
        // Trả danh tính để ghi lịch sử thay vì lấy ID người thao tác từ JSON.
        return user;
    }
    // Đọc JSON gửi lên thành đối tượng. Body là null thì báo 400 thay vì để lỗi 500.
    static <T> T body(HttpServletRequest request, Class<T> type) throws IOException {
        return CatalogHttp.body(JSON.readValue(request.getInputStream(), type));
    }
    // Chuyển sang trang JSP quản trị với các thuộc tính trang nào cũng cần.
    static void view(HttpServletRequest request, HttpServletResponse response, String jsp)
            throws ServletException, IOException {
        request.setAttribute("staffRole", actor(request).role());
        // Mã chống giả mạo để JavaScript gửi lại khi POST.
        request.setAttribute("csrfToken", AuthServletSupport.getCsrfToken(request));
        // Trang chứa thông tin phiên nên trình duyệt không được lưu.
        response.setHeader("Cache-Control", "no-store");
        request.getRequestDispatcher("/WEB-INF/views/admin/" + jsp).forward(request, response);
    }
    // Chuyển kết quả Java thành phản hồi HTTP.
    static void json(HttpServletResponse response, Object value) throws IOException {
        // Báo cho trình duyệt biết nội dung là JSON.
        response.setContentType("application/json");
        // Đặt bảng mã trước khi ghi để bảo toàn tiếng Việt.
        response.setCharacterEncoding("UTF-8");
        // Jackson ghi trực tiếp dữ liệu đã chuyển đổi ra luồng phản hồi.
        JSON.writeValue(response.getOutputStream(), value);
    }

    /** Múi giờ và kiểu ngày dùng chung cho các trang JSP quản trị. */
    static void dates(HttpServletRequest request) {
        request.setAttribute("vnZone", java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        request.setAttribute("dateFormat", java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    /** Tham số lọc để trống thì trả null. Giá trị lạ gây IllegalArgumentException, filter đổi thành 400. */
    static <E extends Enum<E>> E option(HttpServletRequest request, String name, Class<E> type) {
        String raw = request.getParameter(name);
        return raw == null || raw.isBlank() ? null : Enum.valueOf(type, raw);
    }
}
