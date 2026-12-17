package com.fashionstore.controller.admin;

import com.fashionstore.controller.*;
import com.fashionstore.service.ProductService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;

@WebServlet("/api/admin/variants")
public final class AdminProductVariantServlet extends HttpServlet {
    private ProductService service;
    @Override public void init()throws ServletException{service=new ProductService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r); AdminApiSupport.json(w,service.variants(ServletSupport.positiveLong(r,"productId")));
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException{
        AdminApiSupport.actor(r);
        Change b=CatalogHttp.body(AdminApiSupport.JSON.readValue(r.getInputStream(),Change.class));
        long id=service.saveVariant(b.id(),b.productId(),b.sku(),b.variantName(),b.size(),b.color(),b.price(),CatalogHttp.required(b.active(),"active"));
        w.setStatus(b.id()==null?201:200); AdminApiSupport.json(w,Map.of("id",id));
    }
    public record Change(Long id,long productId,String sku,String variantName,String size,String color,BigDecimal price,Boolean active){}
}
