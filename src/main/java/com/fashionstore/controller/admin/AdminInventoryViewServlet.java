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
        // Lấy tên, màu, cỡ của từng biến thể để hiện cạnh mã SKU.
        var labels = inventory.labels();
        // Từ khóa tìm kiếm trên URL (?q=...).
        String query = request.getParameter("q");
        // Bỏ khoảng trắng và đổi chữ thường để so sánh không phân biệt hoa thường.
        String keyword = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        // ?low=1 nghĩa là chỉ xem hàng sắp hết.
        boolean lowOnly = "1".equals(request.getParameter("low"));
        // Lấy toàn bộ tồn kho rồi lọc bằng Stream.
        var matches = inventory.list().stream()
                // Lọc hàng sắp hết: còn bán được không quá ngưỡng LOW_STOCK.
                .filter(item -> !lowOnly || item.getAvailable() <= StaffDashboardDAO.LOW_STOCK)
                // Lọc theo từ khóa trong mã SKU hoặc tên hàng.
                .filter(item -> (item.getSku() + " " + labels.getOrDefault(item.getVariantId(), ""))
                        .toLowerCase(Locale.ROOT).contains(keyword))
                // Gom kết quả lọc thành danh sách.
                .toList();
        // Mỗi trang 20 dòng.
        int size = 20;
        // Số trang lấy từ URL, ép về khoảng hợp lệ.
        int page = PageResult.clamp(CatalogHttp.integer(request, "page", 1), matches.size(), size);
        // Vị trí dòng đầu tiên của trang.
        int start = (page - 1) * size;
        // Cắt đúng đoạn của trang hiện tại và gửi sang JSP với tên 'stock'.
        request.setAttribute("stock", new PageResult<>(matches.subList(start, Math.min(start + size, matches.size())),
                matches.size(), page, size));
        // Các thuộc tính request để JSP đọc bằng EL.
        request.setAttribute("labels", labels);
        request.setAttribute("lowOnly", lowOnly);
        request.setAttribute("lowStock", StaffDashboardDAO.LOW_STOCK);
        // 30 lần điều chỉnh mới nhất cho bảng lịch sử.
        request.setAttribute("adjustments", inventory.recentAdjustments(30));
        // Chuẩn bị múi giờ và định dạng ngày cho JSP.
        AdminApiSupport.dates(request);
        // Gắn vai trò, mã CSRF rồi chuyển tiếp nội bộ sang JSP.
        AdminApiSupport.view(request, response, "inventory.jsp");
    }
}
