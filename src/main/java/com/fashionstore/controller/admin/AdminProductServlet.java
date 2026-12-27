package com.fashionstore.controller.admin;

import com.fashionstore.controller.*;
import com.fashionstore.service.ProductService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/admin/products")
public final class AdminProductServlet extends HttpServlet {
    private ProductService service;
    @Override public void init()throws ServletException{service=new ProductService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r);
        Long id=CatalogHttp.optionalId(r,"id");
        // Trang quản trị gửi q để tìm kiếm, kết quả có ảnh và tổng số dòng.
        if(id==null&&r.getParameter("q")!=null)
            AdminApiSupport.json(w,service.search(r.getParameter("q"),CatalogHttp.integer(r,"page",1),CatalogHttp.integer(r,"size",20)));
        else AdminApiSupport.json(w,id!=null?service.get(id):service.list(CatalogHttp.integer(r,"page",1),CatalogHttp.integer(r,"size",30)));
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r);
        Change b=CatalogHttp.body(AdminApiSupport.JSON.readValue(r.getInputStream(),Change.class));
        long id=service.saveProduct(b.id(),b.categoryId(),b.name(),b.description(),CatalogHttp.required(b.active(),"active"));
        w.setStatus(b.id()==null?201:200);
        AdminApiSupport.json(w,Map.of("id",id));
    }
    public record Change(Long id,long categoryId,String name,String description,Boolean active){}
}
