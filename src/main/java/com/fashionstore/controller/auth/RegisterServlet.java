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

@WebServlet("/auth/register")
public final class RegisterServlet extends HttpServlet {
    private AuthService auth;
    private final AttemptLimiter limiter=new AttemptLimiter(5,10000,Duration.ofMinutes(5));
    @Override public void init()throws ServletException{auth=new AuthService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");
        if(AuthServletSupport.tokenMode(r)){ServletSupport.text(w,200,AuthServletSupport.getCsrfToken(r));return;}
        render(r,w,200,null);
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        r.setCharacterEncoding("UTF-8");w.setHeader("Cache-Control","no-store");
        if(!AuthServletSupport.validCsrf(r)){fail(r,w,403,"Phiên biểu mẫu đã hết hạn. Vui lòng thử lại.");return;}
        if(!limiter.allow(r.getRemoteAddr())){w.setHeader("Retry-After","300");fail(r,w,429,"Quá nhiều lần thử. Vui lòng thử lại sau vài phút.");return;}
        try{
            String pw=r.getParameter("password");
            if(AuthServletSupport.htmlForm(r)&&!Objects.equals(pw,r.getParameter("confirmPassword")))
                throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
            auth.register(r.getParameter("email"),pw,r.getParameter("fullName"),r.getParameter("phone"));
            if(AuthServletSupport.htmlForm(r))ServletSupport.redirect(r,w,"/auth/login?registered=1");
            else ServletSupport.text(w,201,"Registration successful");
        }catch(IllegalArgumentException e){fail(r,w,400,e.getMessage());}
    }
    private void fail(HttpServletRequest r,HttpServletResponse w,int code,String message)throws IOException,ServletException{
        if(AuthServletSupport.htmlForm(r))render(r,w,code,message);else ServletSupport.text(w,code,message);
    }
    private void render(HttpServletRequest r,HttpServletResponse w,int code,String error)throws IOException,ServletException{
        w.setStatus(code);r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));r.setAttribute("error",error);
        for(String key:new String[]{"email","fullName","phone"}){
            String v=r.getParameter(key);if(v!=null&&v.length()<=255)r.setAttribute(key,v);
        }
        r.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(r,w);
    }
}
