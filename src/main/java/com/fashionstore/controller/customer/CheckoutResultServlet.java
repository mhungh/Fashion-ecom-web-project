package com.fashionstore.controller.customer;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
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
        var receipt=service.receipt(customer,ServletSupport.positiveLong(r,"id"));
        r.setAttribute("receipt",receipt);
        r.getRequestDispatcher("/WEB-INF/views/customer/checkout-result.jsp").forward(r,w);
    }
}
