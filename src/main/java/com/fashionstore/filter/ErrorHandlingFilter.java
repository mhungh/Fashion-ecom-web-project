// Gói filter kiểm tra yêu cầu trước khi gọi servlet.
package com.fashionstore.filter;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat, Jackson để xử lý JSON.
import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fashionstore.exception.BusinessException;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// Bao quanh chuỗi filter và servlet để trả lỗi theo cùng định dạng.
public final class ErrorHandlingFilter implements Filter {
    // Ghi chi tiết sự cố vào log máy chủ.
    private static final Logger LOG = Logger.getLogger(ErrorHandlingFilter.class.getName());
    // Jackson tạo JSON và xử lý ký tự đặc biệt trong thông báo.
    private static final ObjectMapper JSON = new ObjectMapper();

    // Nhận yêu cầu trước các bước có thể phát sinh ngoại lệ.
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            // Thực thi các filter sau đó và servlet trong khối try.
            chain.doFilter(request, response);
        // Lỗi nghiệp vụ đã có mã HTTP và thông báo phù hợp.
        } catch (BusinessException e) {
            // Giữ mã lỗi do dịch vụ cung cấp, ví dụ 409 khi thiếu tồn.
            write((HttpServletRequest) request, (HttpServletResponse) response, e.status(), e.getMessage());
        // JSON không đọc được hoặc tham số sai định dạng.
        } catch (JacksonException | IllegalArgumentException e) {
            // Trả mã 400 để phía gọi sửa dữ liệu.
            write((HttpServletRequest) request, (HttpServletResponse) response, 400, "Dữ liệu gửi lên không hợp lệ");
        // Xử lý các ngoại lệ khác chưa có nhánh riêng.
        } catch (Exception e) {
            // Lưu nguyên nhân chi tiết để chẩn đoán trên máy chủ.
            LOG.log(Level.SEVERE, "Application request failed", e);
            // Chỉ gửi lỗi 500 chung cho trình duyệt.
            write((HttpServletRequest) request, (HttpServletResponse) response, 500, "Máy chủ gặp lỗi, hãy thử lại sau");
        }
    }
    // Tạo phản hồi JSON dùng chung cho các loại lỗi.
    private void write(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws IOException, ServletException {
        // Nếu HTTP đã gửi header thì không thể thay phản hồi.
        if (response.isCommitted()) return;
        // Xóa nội dung và header cũ trước khi viết lỗi.
        response.reset();
        // Yêu cầu không lưu kết quả lỗi.
        response.setHeader("Cache-Control", "no-store");
        // Gắn mã HTTP tương ứng.
        response.setStatus(status);
        // Người dùng mở trang bằng trình duyệt thì hiện trang lỗi; lời gọi fetch vẫn nhận JSON.
        String accept = request.getHeader("Accept");
        if ("GET".equals(request.getMethod()) && accept != null && accept.contains("text/html")) {
            boolean admin = request.getServletPath().startsWith("/api/admin/");
            request.setAttribute("error", message);
            request.setAttribute("retryUrl", request.getRequestURI()
                    + (request.getQueryString() == null ? "" : "?" + request.getQueryString()));
            request.setAttribute("homePath", admin ? "/api/admin/home" : "/store/catalog");
            request.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(request, response);
            return;
        }
        // Đánh dấu nội dung là JSON.
        response.setContentType("application/json");
        // Sử dụng bảng mã UTF-8.
        response.setCharacterEncoding("UTF-8");
        // Trả đối tượng có một thuộc tính error cho JavaScript đọc.
        JSON.writeValue(response.getOutputStream(), Map.of("error", message));
    }
}
