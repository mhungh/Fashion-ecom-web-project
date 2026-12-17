package com.fashionstore.filter;

import com.fashionstore.dto.*;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.dao.*;
import com.fashionstore.service.SessionSecurity;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

public final class AuthenticationFilter implements Filter {
    private TransactionManager transactions;
    private final StaffDAO staffDAO=new StaffDAO();
    private final CustomerDAO customerDAO=new CustomerDAO();

    @Override public void init(FilterConfig config)throws ServletException{
        transactions=ServletSupport.transactionManager(config.getServletContext());
    }

    @Override public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain)throws IOException,ServletException{
        HttpServletRequest r=(HttpServletRequest)request;
        HttpServletResponse w=(HttpServletResponse)response;
        w.setHeader("Cache-Control","no-store");
        String path=r.getServletPath();
        boolean admin=path.startsWith("/api/admin/"), customerPath=path.startsWith("/customer/");
        CustomerSession customer=AuthServletSupport.customer(r);
        SessionUser staff=AuthServletSupport.staff(r);

        boolean current;
        if(staff!=null){
            current=transactions.inTransaction(c->SessionSecurity.current(staff,staffDAO.findById(c,staff.userId())));
        }else if(customer!=null){
            current=transactions.inTransaction(c->SessionSecurity.current(customer,customerDAO.findById(c,customer.customerId())));
        }else current=false;
        if(!current){
            HttpSession session=r.getSession(false);
            if(session!=null)session.invalidate();
            boolean view="GET".equals(r.getMethod()) && !AuthServletSupport.textMode(r)
                && (customerPath || path.equals("/auth/change-password") || path.endsWith("/view") || path.equals("/api/admin/home") || path.equals("/api/admin/coupons") || path.equals("/api/admin/payments"));
            if(view){ServletSupport.redirect(r,w,"/auth/login");return;}
            reject(w,401,"Authentication required");return;
        }
        if((admin&&staff==null)||(customerPath&&customer==null)){
            reject(w,403,"Insufficient permission");return;
        }
        if(staff!=null)r.setAttribute(SessionUser.SESSION_KEY,staff);
        if(customer!=null)r.setAttribute(CustomerSession.SESSION_KEY,customer);
        AuthServletSupport.navigation(r);
        chain.doFilter(request,response);
    }
    private void reject(HttpServletResponse out,int status,String message)throws IOException{
        out.setStatus(status);out.setContentType("application/json;charset=UTF-8");
        out.getWriter().write("{\"error\":\""+message+"\"}");
    }
}
