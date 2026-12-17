package com.fashionstore.controller.customer;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.model.Customer;
import com.fashionstore.service.CustomerService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/customer/profile")
public final class ProfileServlet extends HttpServlet {
    private CustomerService service;
    @Override public void init()throws ServletException{service=new CustomerService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{render(r,w,200,null);}
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        r.setCharacterEncoding("UTF-8");w.setHeader("Cache-Control","no-store");
        long id=AuthServletSupport.getCustomerId(r);
        if(id==0){ServletSupport.text(w,401,"Authentication required");return;}
        if(!AuthServletSupport.validCsrf(r)){ServletSupport.text(w,403,"Invalid CSRF token");return;}
        try{
            service.updateProfile(id,r.getParameter("fullName"),r.getParameter("phone"));
            if(AuthServletSupport.htmlForm(r))ServletSupport.redirect(r,w,"/customer/profile?saved=1");
            else ServletSupport.text(w,200,"Profile updated successfully");
        }catch(IllegalArgumentException e){
            if(AuthServletSupport.htmlForm(r))render(r,w,400,e.getMessage());else ServletSupport.text(w,400,e.getMessage());
        }
    }
    private void render(HttpServletRequest r,HttpServletResponse w,int status,String error)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");
        long id=AuthServletSupport.getCustomerId(r);
        if(id==0){ServletSupport.text(w,401,"Authentication required");return;}
        try{
            Customer c=service.getCustomer(id);
            if(AuthServletSupport.textMode(r)){
                ServletSupport.text(w,200,"Full name: "+c.getFullName()+"\nEmail: "+c.getEmail()+"\nPhone: "+c.getPhone());return;
            }
            w.setStatus(status);r.setAttribute("profile",c);r.setAttribute("error",error);
            r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
            if("1".equals(r.getParameter("saved")))r.setAttribute("notice","Đã lưu thông tin.");
            r.getRequestDispatcher("/WEB-INF/views/customer/profile.jsp").forward(r,w);
        }catch(IllegalArgumentException e){ServletSupport.text(w,400,e.getMessage());}
    }
}
