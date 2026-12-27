// Gói filter kiểm tra yêu cầu trước khi gọi servlet.
package com.fashionstore.filter;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.dto.SessionUser;
import com.fashionstore.enums.StaffRole;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Set;

// Kiểm tra quyền trên từng đường dẫn quản trị sau khi đã xác thực.
public final class AuthorizationFilter implements Filter {
    // Nhận yêu cầu, phản hồi và chuỗi xử lý tiếp theo.
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // Chuyển sang kiểu HTTP để đọc đường dẫn.
        HttpServletRequest http = (HttpServletRequest) request;
        // Lấy nhân viên đã được AuthenticationFilter xác minh.
        SessionUser user = (SessionUser) request.getAttribute(SessionUser.SESSION_KEY);
        // Tra tập vai trò có quyền truy cập đường dẫn hiện tại.
        Set<StaffRole> allowed = rolesFor(http.getServletPath());
        // Chặn cả khi thiếu danh tính lẫn khi vai trò không được phép.
        if (user == null || !allowed.contains(user.role())) {
            // Dùng phản hồi HTTP để trả lỗi.
            HttpServletResponse out = (HttpServletResponse) response;
            // Đặt mã 403 cho yêu cầu thiếu quyền.
            out.setStatus(HttpServletResponse.SC_FORBIDDEN);
            // Khai báo định dạng JSON.
            out.setContentType("application/json;charset=UTF-8");
            // Gửi thông báo từ chối cho phía gọi.
            out.getWriter().write("{\"error\":\"Tài khoản không có quyền dùng chức năng này\"}");
            // Kết thúc ngay để servlet không thực thi.
            return;
        }
        // Với vai trò hợp lệ, tiếp tục qua các filter phía sau.
        chain.doFilter(request, response);
    }

    // Quy định quyền tập trung theo đường dẫn servlet.
    static Set<StaffRole> rolesFor(String path) {
        // Cả ba vai trò đều được vào trang chủ nhân viên.
        if (path.equals("/api/admin/home")) return Set.of(StaffRole.ADMIN,StaffRole.SALES_STAFF,StaffRole.INVENTORY_STAFF);
        // Chỉ quản trị viên mở màn hình quản lý tài khoản.
        if (path.equals("/api/admin/accounts/view")) return Set.of(StaffRole.ADMIN);
        // Trang kho và API điều chỉnh dùng chung chính sách.
        if (path.equals("/api/admin/inventory") || path.equals("/api/admin/inventory/view"))
            // Cho phép ADMIN và nhân viên kho.
            return Set.of(StaffRole.ADMIN, StaffRole.INVENTORY_STAFF);
        // Quản trị viên quản lý mã giảm giá.
        if (path.equals("/api/admin/coupons")) return Set.of(StaffRole.ADMIN);
        // Đơn hàng (API và trang JSP) cùng thanh toán thuộc nhóm quyền bán hàng.
        if (path.equals("/api/admin/orders") || path.equals("/api/admin/orders/view") || path.equals("/api/admin/payments"))
            // Quản trị viên và nhân viên bán hàng được thực hiện.
            return Set.of(StaffRole.ADMIN, StaffRole.SALES_STAFF);
        // Xét riêng đường dẫn quản lý vận chuyển.
        if (path.equals("/api/admin/shipments") || path.equals("/api/admin/shipments/view"))
            // Cả ba vai trò đều được xử lý vận đơn.
            return Set.of(StaffRole.ADMIN, StaffRole.SALES_STAFF, StaffRole.INVENTORY_STAFF);
        // Nhóm quản trị danh mục, sản phẩm, SKU, hình ảnh và trang catalog nội bộ.
        if (Set.of("/api/admin/categories", "/api/admin/products", "/api/admin/variants",
                "/api/admin/product-images", "/api/admin/catalog/view").contains(path))
            // Chỉ ADMIN có quyền.
            return Set.of(StaffRole.ADMIN);
        // Kiểm soát hai API tài khoản khách và nhân viên.
        if (path.equals("/api/admin/customers") || path.equals("/api/admin/staff"))
            // Chỉ ADMIN có quyền.
            return Set.of(StaffRole.ADMIN);
        // Đường dẫn mới chưa khai báo sẽ bị từ chối theo mặc định.
        return Set.of(); // fail closed for any future admin endpoint accidentally covered by this filter
    }
}
