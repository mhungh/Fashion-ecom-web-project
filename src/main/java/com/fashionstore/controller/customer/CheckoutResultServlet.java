package com.fashionstore.controller.customer;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.exception.BusinessException;
import com.fashionstore.service.CheckoutService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
@WebServlet("/customer/checkout-result")
public final class CheckoutResultServlet extends HttpServlet {
    private CheckoutService service;
    @Override public void init()throws ServletException{service=new CheckoutService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");
        long customer=AuthServletSupport.getCustomerId(r);
        if(customer==0){ServletSupport.text(w,401,"Authentication required");return;}
        try{
            r.setAttribute("receipt",service.receipt(customer,ServletSupport.positiveLong(r,"id")));
            // Mã CSRF cho form hủy đơn, và thông báo sau khi chuyển trang.
            r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
            if("1".equals(r.getParameter("cancelled")))r.setAttribute("notice","Đã hủy đơn hàng.");
            if("1".equals(r.getParameter("failed")))r.setAttribute("error","Đơn không còn hủy được vì hàng đã xuất kho hoặc đơn đã đóng.");
        }catch(BusinessException e){
            // Đơn của khách khác cũng báo không tìm thấy, để không lộ đơn đó có tồn tại.
            ServletSupport.errorPage(r,w,e.status(),"Không tìm thấy đơn hàng.");return;
        }catch(IllegalArgumentException e){
            ServletSupport.errorPage(r,w,400,"Mã đơn hàng không hợp lệ.");return;
        }
        r.getRequestDispatcher("/WEB-INF/views/customer/checkout-result.jsp").forward(r,w);
    }
}
