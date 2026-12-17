package com.fashionstore.controller.admin;

import com.fashionstore.controller.*;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.service.ProductService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/admin/product-images")
public final class AdminProductImageServlet extends HttpServlet {
    private ProductService service;
    @Override public void init()throws ServletException{service=new ProductService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r); AdminApiSupport.json(w,service.images(ServletSupport.positiveLong(r,"productId")));
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r);
        Change b=CatalogHttp.body(AdminApiSupport.JSON.readValue(r.getInputStream(),Change.class));
        if("delete".equals(b.action())){
            if(b.id()==null)throw new ValidationException("Image ID is required");
            service.deleteImage(b.productId(),b.id()); w.setStatus(204); return;
        }
        if(!"save".equals(b.action()))throw new ValidationException("Unknown action");
        long id=service.saveImage(b.id(),b.productId(),b.imageUrl(),CatalogHttp.required(b.primary(),"primary"),b.sortOrder());
        w.setStatus(b.id()==null?201:200); AdminApiSupport.json(w,Map.of("id",id));
    }
    public record Change(String action,Long id,long productId,String imageUrl,Boolean primary,int sortOrder){}
}
