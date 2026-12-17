
package com.fashionstore.controller.auth;

import com.fashionstore.controller.ServletSupport;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/auth/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession(false);

        if (session == null || AuthServletSupport.getUserId(request) == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        session.invalidate();
        if(AuthServletSupport.htmlForm(request))ServletSupport.redirect(request,response,"/auth/login");
        else ServletSupport.text(response, 200, "Logout successful");
    }
}
