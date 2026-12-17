package com.fashionstore.controller.store;

import com.fashionstore.controller.*;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.exception.BusinessException;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/store/catalog")
public final class CatalogServlet extends HttpServlet {
    private CatalogService service;
    @Override public void init()throws ServletException{service=new CatalogService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        try{
            AuthServletSupport.navigation(r);
            w.setHeader("Cache-Control","no-store");
            String q=r.getParameter("q"); Long category=CatalogHttp.optionalId(r,"category");
            int page=CatalogHttp.integer(r,"page",1);
            var result=service.page(q,category,page,12);
            r.setAttribute("items",result.items()); r.setAttribute("categories",result.categories());
            r.setAttribute("q",q==null?"":q); r.setAttribute("category",category);
            r.setAttribute("pageNumber",page); r.setAttribute("hasNext",result.hasNext() && page<10000);
            r.getRequestDispatcher("/WEB-INF/views/store/catalog.jsp").forward(r,w);
        }catch(BusinessException e){ServletSupport.text(w,e.status(),e.getMessage());}
        catch(IllegalArgumentException e){ServletSupport.text(w,400,"Invalid filter");}
    }
}
