package com.fashionstore.controller.admin;

import com.fashionstore.controller.auth.AuthServletSupport;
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
        var principal = AdminApiSupport.actor(request);
        request.setAttribute("staffRole", principal.role());
        request.setAttribute("csrfToken", AuthServletSupport.getCsrfToken(request));
        response.setHeader("Cache-Control", "no-store");
        request.getRequestDispatcher("/WEB-INF/views/admin/commerce/orders.jsp").forward(request, response);
    }
}
