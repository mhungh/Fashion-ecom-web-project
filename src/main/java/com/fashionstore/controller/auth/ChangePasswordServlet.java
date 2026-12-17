package com.fashionstore.controller.auth;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.service.AuthService;
import com.fashionstore.util.AttemptLimiter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.Duration;
import java.util.Objects;

@WebServlet("/auth/change-password")
public final class ChangePasswordServlet extends HttpServlet {
    private AuthService auth;
    private final AttemptLimiter limiter=new AttemptLimiter(10,10000,Duration.ofMinutes(5));
    @Override public void init()throws ServletException{auth=new AuthService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{render(r,w,200,null);}
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        r.setCharacterEncoding("UTF-8");w.setHeader("Cache-Control","no-store");
        long userId=AuthServletSupport.getUserId(r);
        if(userId==0){ServletSupport.text(w,401,"Authentication required");return;}
        if(!AuthServletSupport.validCsrf(r)){fail(r,w,403,"Phiên biểu mẫu đã hết hạn.");return;}
        if(!limiter.allow(Long.toString(userId))){w.setHeader("Retry-After","300");fail(r,w,429,"Quá nhiều lần thử. Vui lòng thử lại sau vài phút.");return;}
        try{
            String next=r.getParameter("newPassword");
            if(AuthServletSupport.htmlForm(r)&&!Objects.equals(next,r.getParameter("confirmPassword")))
                throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
            if(Objects.equals(next,r.getParameter("oldPassword")))throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu cũ.");
            auth.changePassword(userId,r.getParameter("oldPassword"),next);
            r.getSession(false).invalidate();
            if(AuthServletSupport.htmlForm(r))ServletSupport.redirect(r,w,"/auth/login?changed=1");
            else ServletSupport.text(w,200,"Password changed. Please login again.");
        }catch(IllegalArgumentException e){fail(r,w,400,e.getMessage());}
    }
    private void fail(HttpServletRequest r,HttpServletResponse w,int code,String message)throws IOException,ServletException{
        if(AuthServletSupport.htmlForm(r))render(r,w,code,message);else ServletSupport.text(w,code,message);
    }
    private void render(HttpServletRequest r,HttpServletResponse w,int code,String message)throws IOException,ServletException{
        if(AuthServletSupport.getUserId(r)==0){ServletSupport.text(w,401,"Authentication required");return;}
        w.setHeader("Cache-Control","no-store");w.setStatus(code);
        r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));r.setAttribute("error",message);
        r.getRequestDispatcher("/WEB-INF/views/auth/change-password.jsp").forward(r,w);
    }
}
