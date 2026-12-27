
package com.fashionstore.controller;

import com.fashionstore.config.AppContextListener;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public final class ServletSupport {

    private ServletSupport() {
    }

    public static TransactionManager transactionManager(ServletContext context) throws ServletException {
        Object value = context.getAttribute(AppContextListener.TRANSACTION_MANAGER_KEY);

        if (!(value instanceof TransactionManager tx)) {
            throw new ServletException("TransactionManager is not available");
        }

        return tx;
    }

    public static long positiveLong(HttpServletRequest request, String name) {
        try {
            long value = Long.parseLong(request.getParameter(name));

            if (value <= 0) {
                throw new IllegalArgumentException(name + " không hợp lệ");
            }

            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " không hợp lệ");
        }
    }

    /** Redirect only to a server-chosen context-relative route (POST/redirect/GET). */
    public static void redirect(HttpServletRequest request,HttpServletResponse response,String path) {
        if(!path.startsWith("/")||path.startsWith("//")||path.contains("\r")||path.contains("\n"))
            throw new IllegalArgumentException("Invalid route");
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location",request.getContextPath()+path);
    }

    /** Hiển thị lỗi bằng trang JSP cho người dùng trình duyệt, thay cho JSON của ErrorHandlingFilter. */
    public static void errorPage(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws ServletException, IOException {
        response.setStatus(status);
        request.setAttribute("error", message);
        request.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(request, response);
    }

    public static void text(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(message);
    }
}
