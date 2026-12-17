package com.fashionstore.controller.admin;

import com.fashionstore.controller.*;
import com.fashionstore.service.CategoryService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/admin/categories")
public final class AdminCategoryServlet extends HttpServlet {
    private CategoryService service;
    @Override public void init()throws ServletException{service=new CategoryService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r); AdminApiSupport.json(w,service.list(false));
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r);
        Change b=CatalogHttp.body(AdminApiSupport.JSON.readValue(r.getInputStream(),Change.class));
        long id=service.save(b.id(),b.name(),CatalogHttp.required(b.active(),"active"));
        w.setStatus(b.id()==null?201:200);
        AdminApiSupport.json(w,Map.of("id",id));
    }
    public record Change(Long id,String name,Boolean active){}
}
