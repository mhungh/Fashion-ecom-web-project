package com.fashionstore.controller.admin;

import com.fashionstore.controller.CatalogHttp;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.service.ShipmentService;
import com.fashionstore.service.StaffServices;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/** Trang vận chuyển. Nhân viên kho xem hàng cần đóng gói rồi xuất kho tại đây. */
@WebServlet("/api/admin/shipments/view")
public final class AdminShipmentsViewServlet extends HttpServlet {
    private ShipmentService shipments;

    @Override public void init() throws ServletException {
        shipments = StaffServices.shipments(ServletSupport.transactionManager(getServletContext()));
    }

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long id = CatalogHttp.optionalId(request, "id");
        if (id != null) request.setAttribute("detail", shipments.get(id));
        request.setAttribute("shipments", shipments.list(100));
        request.setAttribute("vnZone", java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        request.setAttribute("dateFormat", java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        AdminApiSupport.view(request, response, "shipments.jsp");
    }
}
