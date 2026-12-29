package com.fashionstore.controller.admin;

// Lớp của cửa hàng và Servlet của Tomcat.
import com.fashionstore.controller.CatalogHttp;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.service.ShipmentService;
import com.fashionstore.service.StaffServices;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/** Trang vận chuyển. Nhân viên kho xem hàng cần đóng gói rồi xuất kho tại đây. */
// Địa chỉ trang vận chuyển.
@WebServlet("/api/admin/shipments/view")
// Trang dựng HTML ở máy chủ bằng JSP.
public final class AdminShipmentsViewServlet extends HttpServlet {
    // Dịch vụ vận chuyển dùng chung cho mọi request.
    private ShipmentService shipments;

    // Tomcat gọi init một lần khi nạp servlet.
    @Override public void init() throws ServletException {
        // Tạo dịch vụ từ bộ quản lý giao dịch của ứng dụng.
        shipments = StaffServices.shipments(ServletSupport.transactionManager(getServletContext()));
    }

    // GET: hiển thị danh sách vận đơn.
    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // ?id=... là vận đơn đang được mở (không bắt buộc).
        Long id = CatalogHttp.optionalId(request, "id");
        // Có id thì nạp chi tiết và danh sách hàng cần đóng gói.
        if (id != null) request.setAttribute("detail", shipments.get(id));
        // Tìm theo trạng thái, từ khóa, số trang, mỗi trang 20 dòng.
        request.setAttribute("list", shipments.search(AdminApiSupport.option(request, "status", ShipmentStatus.class),
                request.getParameter("q"), CatalogHttp.integer(request, "page", 1), 20));
        // Danh sách trạng thái cho ô lọc.
        request.setAttribute("statuses", ShipmentStatus.values());
        // Múi giờ và định dạng ngày cho JSP.
        AdminApiSupport.dates(request);
        // Forward sang shipments.jsp.
        AdminApiSupport.view(request, response, "shipments.jsp");
    }
}
