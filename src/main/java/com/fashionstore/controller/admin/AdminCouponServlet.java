package com.fashionstore.controller.admin;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.enums.CouponType;
import com.fashionstore.exception.BusinessException;
import com.fashionstore.model.Coupon;
import com.fashionstore.service.CouponService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
@WebServlet("/api/admin/coupons")
public final class AdminCouponServlet extends HttpServlet {
    private CouponService service;
    @Override public void init()throws ServletException{service=new CouponService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        AdminApiSupport.actor(r);render(r,w,200,null);
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        AdminApiSupport.actor(r);r.setCharacterEncoding("UTF-8");
        try{
            long id=r.getParameter("id")==null||r.getParameter("id").isBlank()?0:ServletSupport.positiveLong(r,"id");
            service.save(new Coupon(id,r.getParameter("code"),CouponType.valueOf(r.getParameter("type")==null?"":r.getParameter("type")),
                decimal(r,"value",false),decimal(r,"minOrderAmount",false),decimal(r,"maxDiscount",true),
                time(r,"startsAt"),time(r,"endsAt"),limit(r),"true".equals(r.getParameter("active"))));
            ServletSupport.redirect(r,w,"/api/admin/coupons?saved=1");
        }catch(BusinessException e){render(r,w,e.status(),e.getMessage());}
        catch(IllegalArgumentException|DateTimeParseException e){render(r,w,400,"Invalid coupon fields; check numbers and ISO-8601 time with offset");}
    }
    private void render(HttpServletRequest r,HttpServletResponse w,int status,String error)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");w.setStatus(status);
        var entries=service.list();r.setAttribute("coupons",entries);
        if(r.getParameter("edit")!=null){
            long id=ServletSupport.positiveLong(r,"edit");
            r.setAttribute("editing",entries.stream().filter(x->x.coupon().id()==id).findFirst().orElseThrow(()->new com.fashionstore.exception.NotFoundException("Coupon not found")).coupon());
        }
        // Failed edit should retain target id, never silently switch to insert.
        if(status>=400&&r.getParameter("id")!=null&&!r.getParameter("id").isBlank()){
            long id=ServletSupport.positiveLong(r,"id");
            r.setAttribute("editing",entries.stream().filter(x->x.coupon().id()==id).findFirst().orElseThrow(()->new com.fashionstore.exception.NotFoundException("Coupon not found")).coupon());
        }
        r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));r.setAttribute("error",error);
        if("1".equals(r.getParameter("saved")))r.setAttribute("notice","Đã lưu mã giảm giá");
        r.getRequestDispatcher("/WEB-INF/views/admin/commerce/coupons.jsp").forward(r,w);
    }
    private BigDecimal decimal(HttpServletRequest r,String field,boolean optional){
        String v=r.getParameter(field);if(v==null||v.isBlank()){if(optional)return null;throw new IllegalArgumentException(field);}
        if(!v.matches("[0-9]{1,17}(\\.[0-9]{1,2})?"))throw new IllegalArgumentException(field);
        return new BigDecimal(v);
    }
    private OffsetDateTime time(HttpServletRequest r,String field){
        String v=r.getParameter(field);if(v==null)throw new IllegalArgumentException(field);
        return OffsetDateTime.parse(v);
    }
    private Integer limit(HttpServletRequest r){String v=r.getParameter("usageLimit");return v==null||v.isBlank()?null:Integer.valueOf(v);}
}
