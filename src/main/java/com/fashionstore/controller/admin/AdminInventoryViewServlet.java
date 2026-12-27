// Gói admin tiếp nhận yêu cầu HTTP của nhân viên.
package com.fashionstore.controller.admin;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.StaffServices;
import com.fashionstore.controller.ServletSupport;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// IOException biểu diễn lỗi đọc hoặc ghi khi chuyển tiếp sang JSP.
import java.io.IOException;

// Tomcat chuyển yêu cầu tại /api/admin/inventory/view đến servlet này.
@WebServlet("/api/admin/inventory/view")
// Chuẩn bị dữ liệu cho trang JSP quản lý tồn kho.
public final class AdminInventoryViewServlet extends HttpServlet {
    // Dịch vụ đọc các dòng hàng trong kho.
    private InventoryService inventory;

    @Override
    // Tomcat gọi một lần để chuẩn bị dịch vụ trước khi nhận yêu cầu.
    public void init() throws ServletException {
        inventory = StaffServices.inventory(ServletSupport.transactionManager(getServletContext()));
    }

    @Override
    // GET đọc dữ liệu để trả về cho người dùng.
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Thuộc tính stock cung cấp danh sách cho vòng lặp c:forEach.
        request.setAttribute("stock", inventory.list());
        request.setAttribute("labels", inventory.labels());
        request.setAttribute("lowStock", com.fashionstore.dao.StaffDashboardDAO.LOW_STOCK);
        request.setAttribute("adjustments", inventory.recentAdjustments(30));
        AdminApiSupport.dates(request);
        // Gắn vai trò, mã CSRF rồi chuyển tiếp nội bộ sang JSP.
        AdminApiSupport.view(request, response, "inventory.jsp");
    }
}
