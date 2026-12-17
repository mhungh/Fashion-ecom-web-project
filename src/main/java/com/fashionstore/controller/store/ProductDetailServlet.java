package com.fashionstore.controller.store;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.exception.BusinessException;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/store/product")
public final class ProductDetailServlet extends HttpServlet {
    private CatalogService service;
    @Override public void init()throws ServletException{service=new CatalogService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        try{
            AuthServletSupport.navigation(r);
            w.setHeader("Cache-Control","no-store");
            var detail=service.detail(ServletSupport.positiveLong(r,"id"));
            r.setAttribute("product",detail.product()); r.setAttribute("variants",detail.variants()); r.setAttribute("images",detail.images());
            boolean customer=AuthServletSupport.getCustomerId(r)>0;
            r.setAttribute("isCustomer",customer);
            if(customer)r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
            w.setHeader("Cache-Control","no-store");
            r.getRequestDispatcher("/WEB-INF/views/store/product-detail.jsp").forward(r,w);
        }catch(BusinessException e){ServletSupport.text(w,e.status(),e.getMessage());}
        catch(IllegalArgumentException e){ServletSupport.text(w,400,"Invalid product ID");}
    }
}
