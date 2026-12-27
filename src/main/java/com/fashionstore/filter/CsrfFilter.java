// Gói filter kiểm tra yêu cầu trước khi gọi servlet.
package com.fashionstore.filter;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.dto.SessionUser;
import com.fashionstore.controller.auth.AuthServletSupport;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// Kiểm tra mã CSRF cho yêu cầu ghi trong khu vực quản trị.
public final class CsrfFilter implements Filter {
    // Filter chạy trước khi servlet xử lý dữ liệu.
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // Dùng request HTTP để lấy phương thức, header và phiên.
        HttpServletRequest http = (HttpServletRequest) request;
        // Với các phương thức chỉ đọc, chuyển tiếp rồi kết thúc filter này.
        if (isSafe(http.getMethod())) { chain.doFilter(request, response); return; }
        // Chỉ tìm phiên đang có, không tạo phiên mới.
        HttpSession session = http.getSession(false);
        // Mã đối chiếu do máy chủ lưu trong phiên.
        Object expected = session == null ? null : session.getAttribute(SessionUser.CSRF_KEY);
        // API JSON như điều chỉnh kho gửi mã bằng header này.
        String supplied = http.getHeader("X-CSRF-Token");
        // Only the two HTML commerce forms use form tokens; retain header-only for other admin APIs.
        // Chỉ xét phương án đọc từ biểu mẫu nếu POST thiếu header.
        if (supplied==null && ("POST".equals(http.getMethod()))
                // Giới hạn ngoại lệ này ở hai trang coupon và thanh toán.
                && ("/api/admin/coupons".equals(http.getServletPath()) || "/api/admin/payments".equals(http.getServletPath()))
                // Kiểm tra đúng kiểu dữ liệu biểu mẫu trước khi đọc trường.
                && http.getContentType()!=null && http.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("application/x-www-form-urlencoded")) {
            // Chọn UTF-8 trước khi giải mã tham số.
            http.setCharacterEncoding("UTF-8");
            // Lấy mã do trường ẩn trong biểu mẫu gửi lên.
            supplied=http.getParameter("csrfToken");
        }
        // Yêu cầu có mã trong phiên, có mã gửi lên và hai mã khớp nhau.
        if (!(expected instanceof String token) || supplied == null || !constantTime(token, supplied)
                // Kiểm tra thêm nguồn yêu cầu nếu trình duyệt gửi Origin.
                || !AuthServletSupport.sameOriginIfPresent(http)) {
            // Chuẩn bị phản hồi khi kiểm tra thất bại.
            HttpServletResponse out = (HttpServletResponse) response;
            // Từ chối yêu cầu bằng HTTP 403.
            out.setStatus(HttpServletResponse.SC_FORBIDDEN);
            // Chọn kiểu phản hồi JSON.
            out.setContentType("application/json;charset=UTF-8");
            // Báo lỗi mà không đưa mã CSRF vào phản hồi.
            out.getWriter().write("{\"error\":\"Phiên làm việc không hợp lệ, hãy tải lại trang\"}");
            // Dừng trước khi dữ liệu có thể bị thay đổi.
            return;
        }
        // Mã hợp lệ thì chuyển tiếp.
        chain.doFilter(request, response);
    }

    // Nhóm phương thức không cần mã CSRF theo quy ước ứng dụng.
    private boolean isSafe(String method) {
        // GET, HEAD và OPTIONS không được dùng để sửa dữ liệu.
        return "GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method);
    }
    // So sánh hai chuỗi mã dưới dạng byte.
    private boolean constantTime(String a, String b) {
        // Dùng hàm so sánh của Java thay vì tự dừng tại ký tự sai đầu tiên.
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
