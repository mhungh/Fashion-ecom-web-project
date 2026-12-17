package com.fashionstore.controller.admin;
import com.fashionstore.controller.auth.AuthServletSupport;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/api/admin/home")
public final class StaffHomeServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        var actor=AdminApiSupport.actor(r);
        r.setAttribute("staffRole",actor.role());r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
        w.setHeader("Cache-Control","no-store");
        r.getRequestDispatcher("/WEB-INF/views/admin/home.jsp").forward(r,w);
    }
}
