package com.fashionstore.controller.admin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/** A protected HTML shell; all staff operations use the existing JSON APIs. */
@WebServlet("/api/admin/orders/view")
public final class AdminOrdersViewServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        AdminApiSupport.view(request, response, "commerce/orders.jsp");
    }
}
