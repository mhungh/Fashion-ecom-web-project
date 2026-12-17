package com.fashionstore.filter;

import com.fashionstore.dto.SessionUser;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.dao.StaffDAO;
import com.fashionstore.model.Staff;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

public final class AuthenticationFilter implements Filter {
    private TransactionManager transactionManager;
    private final StaffDAO staffDAO = new StaffDAO();

    @Override
    public void init(FilterConfig config) throws ServletException {
        transactionManager = ServletSupport.transactionManager(config.getServletContext());
    }

    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        ((HttpServletResponse) response).setHeader("Cache-Control", "no-store");
        HttpSession session = http.getSession(false);
        Object principal = session == null ? null : session.getAttribute(SessionUser.SESSION_KEY);
        if (!(principal instanceof SessionUser user)) {
            reject((HttpServletResponse) response);
            return;
        }

        Staff staff = transactionManager.inTransaction(c -> staffDAO.findById(c, user.userId()));
        if (staff == null || !staff.isActive() || staff.getId() != user.staffId() || staff.getRole() != user.role()) {
            session.invalidate();
            reject((HttpServletResponse) response);
            return;
        }

        request.setAttribute(SessionUser.SESSION_KEY, user);
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse out) throws IOException {
        out.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        out.setContentType("application/json");
        out.getWriter().write("{\"error\":\"Authentication required\"}");
    }
}
