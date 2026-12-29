package com.fashionstore.controller.customer;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.model.Address;
import com.fashionstore.service.AddressService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

@WebServlet("/customer/address")
public final class AddressServlet extends HttpServlet {
    private AddressService service;
    // Danh mục tỉnh/phường đọc một lần khi servlet khởi động.
    private com.fashionstore.util.VietnamUnits units;
    @Override public void init()throws ServletException{
        service=new AddressService(ServletSupport.transactionManager(getServletContext()));
        try(var in=getServletContext().getResourceAsStream("/assets/data/vn-units.json")){units=new com.fashionstore.util.VietnamUnits(in);}
        catch(IOException e){throw new ServletException(e);}
    }
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");
        long id=AuthServletSupport.getCustomerId(r);
        if(id==0){ServletSupport.text(w,401,"Authentication required");return;}
        try{
            if(AuthServletSupport.textMode(r)){
                StringBuilder text=new StringBuilder();
                for(Address a:service.getAddresses(id))text.append(a.getId()).append(" | ").append(a.getStreet()).append(", ").append(a.getWard()).append(", ").append(a.getCity()).append(" | Default: ").append(a.isDefault()).append("\n");
                ServletSupport.text(w,200,text.toString());return;
            }
            if(r.getParameter("edit")!=null)renderForm(r,w,200,service.getAddress(id,ServletSupport.positiveLong(r,"edit")),null);
            else if("1".equals(r.getParameter("new")))renderForm(r,w,200,new Address(),null);
            else renderList(r,w,200,id,null);
        }catch(IllegalArgumentException e){renderList(r,w,400,id,e.getMessage());}
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        r.setCharacterEncoding("UTF-8");w.setHeader("Cache-Control","no-store");
        long customerId=AuthServletSupport.getCustomerId(r);
        if(customerId==0){ServletSupport.text(w,401,"Authentication required");return;}
        if(!AuthServletSupport.validCsrf(r)){ServletSupport.text(w,403,"Invalid CSRF token");return;}
        String action=r.getParameter("action");Address address=null;
        try{
            if("add".equals(action)){address=readAddress(r);requireKnownUnit(address);service.addAddress(customerId,address);}
            else if("update".equals(action)){
                long id=ServletSupport.positiveLong(r,"id");
                address=readAddress(r);address.setId(id);requireKnownUnit(address);service.updateAddress(customerId,address);
            }else if("delete".equals(action))service.deleteAddress(customerId,ServletSupport.positiveLong(r,"id"));
            else if("setDefault".equals(action))service.setDefaultAddress(customerId,ServletSupport.positiveLong(r,"id"));
            else throw new IllegalArgumentException("Thao tác không hợp lệ");
            if(AuthServletSupport.htmlForm(r))ServletSupport.redirect(r,w,"/customer/address?saved=1");
            else ServletSupport.text(w,200,"Address operation successful");
        }catch(IllegalArgumentException e){
            if(!AuthServletSupport.htmlForm(r)){ServletSupport.text(w,400,e.getMessage());return;}
            if(address!=null && ("add".equals(action)||address.getId()>0))renderForm(r,w,400,address,e.getMessage());
            else renderList(r,w,400,customerId,e.getMessage());
        }
    }
    private void renderList(HttpServletRequest r,HttpServletResponse w,int status,long id,String error)throws IOException,ServletException{
        try{
            List<Address> list=service.getAddresses(id);
            w.setStatus(status);r.setAttribute("addresses",list);r.setAttribute("error",error);
            r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
            if("1".equals(r.getParameter("saved")))r.setAttribute("notice","Đã cập nhật sổ địa chỉ.");
            r.getRequestDispatcher("/WEB-INF/views/customer/addresses.jsp").forward(r,w);
        }catch(IllegalArgumentException e){ServletSupport.text(w,400,e.getMessage());}
    }
    private void renderForm(HttpServletRequest r,HttpServletResponse w,int status,Address address,String error)throws IOException,ServletException{
        w.setStatus(status);r.setAttribute("address",address);r.setAttribute("error",error);
        r.setAttribute("provinces",units.provinces());r.setAttribute("wards",units.wards(address.getCity()));
        r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
        r.getRequestDispatcher("/WEB-INF/views/customer/address-form.jsp").forward(r,w);
    }
    // Phường phải thuộc đúng tỉnh trong danh mục.
    private void requireKnownUnit(Address a){
        if(!units.contains(a.getCity(),a.getWard()))throw new IllegalArgumentException("Hãy chọn tỉnh/thành và phường/xã trong danh sách");
    }
    private Address readAddress(HttpServletRequest r){
        Address a=new Address();
        a.setStreet(clean(r.getParameter("street")));a.setWard(clean(r.getParameter("ward")));
        a.setDistrict(null); // Từ 01/07/2025 không còn cấp quận/huyện.
        a.setCity(clean(r.getParameter("city")));
        a.setDefault("true".equals(r.getParameter("isDefault")));return a;
    }
    private String clean(String value){return value==null?null:value.strip();}
}
