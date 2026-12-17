package com.fashionstore.controller.admin;

import com.fashionstore.controller.auth.AuthServletSupport;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/api/admin/catalog/view")
public final class AdminCatalogViewServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        AdminApiSupport.actor(r);
        r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
        w.setHeader("Cache-Control","no-store");
        r.getRequestDispatcher("/WEB-INF/views/admin/catalog.jsp").forward(r,w);
    }
}
