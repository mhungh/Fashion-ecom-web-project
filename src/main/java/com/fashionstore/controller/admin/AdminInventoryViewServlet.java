// Gói admin tiếp nhận yêu cầu HTTP của nhân viên.
package com.fashionstore.controller.admin;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.controller.CatalogHttp;
import com.fashionstore.dao.StaffDashboardDAO;
import com.fashionstore.dto.PageResult;
import com.fashionstore.service.InventoryService;
import java.util.Locale;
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
        var labels = inventory.labels();
        String query = request.getParameter("q");
        String keyword = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        boolean lowOnly = "1".equals(request.getParameter("low"));
        var matches = inventory.list().stream()
                .filter(item -> !lowOnly || item.getAvailable() <= StaffDashboardDAO.LOW_STOCK)
                .filter(item -> (item.getSku() + " " + labels.getOrDefault(item.getVariantId(), ""))
                        .toLowerCase(Locale.ROOT).contains(keyword))
                .toList();
        int size = 20;
        int page = PageResult.clamp(CatalogHttp.integer(request, "page", 1), matches.size(), size);
        int start = (page - 1) * size;
        request.setAttribute("stock", new PageResult<>(matches.subList(start, Math.min(start + size, matches.size())),
                matches.size(), page, size));
        request.setAttribute("labels", labels);
        request.setAttribute("lowOnly", lowOnly);
        request.setAttribute("lowStock", StaffDashboardDAO.LOW_STOCK);
        request.setAttribute("adjustments", inventory.recentAdjustments(30));
        AdminApiSupport.dates(request);
        // Gắn vai trò, mã CSRF rồi chuyển tiếp nội bộ sang JSP.
        AdminApiSupport.view(request, response, "inventory.jsp");
    }
}
