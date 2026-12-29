package com.fashionstore.controller.auth;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.model.*;
import com.fashionstore.service.AuthService;
import com.fashionstore.util.AttemptLimiter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.Duration;

@WebServlet("/auth/login")
public final class LoginServlet extends HttpServlet {
    private AuthService auth;
    private final AttemptLimiter limiter=new AttemptLimiter(10,10000,Duration.ofMinutes(5));

    @Override public void init()throws ServletException{auth=new AuthService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");
        if(AuthServletSupport.tokenMode(r)){ServletSupport.text(w,200,AuthServletSupport.getCsrfToken(r));return;}
        render(r,w,200,null);
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        r.setCharacterEncoding("UTF-8");w.setHeader("Cache-Control","no-store");
        if(!AuthServletSupport.validCsrf(r)){fail(r,w,403,"Phiên biểu mẫu đã hết hạn. Vui lòng thử lại.");return;}
        if(!limiter.allow(r.getRemoteAddr())){
            w.setHeader("Retry-After","300");
            fail(r,w,429,"Quá nhiều lần thử. Vui lòng thử lại sau vài phút.");return;
        }
        try{
            User user=auth.login(r.getParameter("email"),r.getParameter("password"));
            limiter.release(r.getRemoteAddr());
            AuthServletSupport.establishSession(r,user);
            if(AuthServletSupport.htmlForm(r))
                ServletSupport.redirect(r,w,user instanceof Staff?"/api/admin/home":"/store/catalog");
            else ServletSupport.text(w,200,user instanceof Staff?"Staff login successful":"Customer login successful");
        }catch(IllegalArgumentException e){fail(r,w,401,"Email hoặc mật khẩu không hợp lệ.");}
    }
    private void fail(HttpServletRequest r,HttpServletResponse w,int code,String message)throws IOException,ServletException{
        if(AuthServletSupport.htmlForm(r))render(r,w,code,message);else ServletSupport.text(w,code,message);
    }
    private void render(HttpServletRequest r,HttpServletResponse w,int code,String error)throws IOException,ServletException{
        w.setStatus(code);r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));r.setAttribute("error",error);
        if("1".equals(r.getParameter("registered")))r.setAttribute("notice","Đăng ký thành công. Hãy đăng nhập.");
        else if("1".equals(r.getParameter("changed")))r.setAttribute("notice","Đã đổi mật khẩu. Hãy đăng nhập lại.");
        String email=r.getParameter("email");
        if(email!=null&&email.length()<=255)r.setAttribute("email",email);
        r.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(r,w);
    }
}
