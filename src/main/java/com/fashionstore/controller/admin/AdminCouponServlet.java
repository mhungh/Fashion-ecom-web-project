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
    private static final java.time.ZoneId VN=java.time.ZoneId.of("Asia/Ho_Chi_Minh");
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
        catch(IllegalArgumentException|DateTimeParseException e){render(r,w,400,"Thông tin mã giảm giá chưa hợp lệ. Kiểm tra lại số tiền và thời gian.");}
    }
    private void render(HttpServletRequest r,HttpServletResponse w,int status,String error)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");w.setStatus(status);
        var entries=service.list();r.setAttribute("coupons",entries);
        // Lưu lỗi thì giữ lại coupon đang sửa theo id, còn mở trang thì lấy theo edit.
        String key=status>=400&&r.getParameter("id")!=null&&!r.getParameter("id").isBlank()?"id":"edit";
        if(r.getParameter(key)!=null){
            try{
                long id=ServletSupport.positiveLong(r,key);
                var found=entries.stream().map(x->x.coupon()).filter(x->x.id()==id).findFirst();
                if(found.isPresent())r.setAttribute("editing",found.get());
                else if(error==null){w.setStatus(404);error="Không tìm thấy mã giảm giá";}
            }catch(IllegalArgumentException e){
                if(error==null){w.setStatus(400);error="ID mã giảm giá không hợp lệ";}
            }
        }
        r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));r.setAttribute("error",error);
        if("1".equals(r.getParameter("saved")))r.setAttribute("notice","Đã lưu mã giảm giá");
        r.setAttribute("vnZone",VN);r.setAttribute("dateFormat",java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        r.setAttribute("inputFormat",java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        r.getRequestDispatcher("/WEB-INF/views/admin/commerce/coupons.jsp").forward(r,w);
    }
    private BigDecimal decimal(HttpServletRequest r,String field,boolean optional){
        String v=r.getParameter(field);if(v==null||v.isBlank()){if(optional)return null;throw new IllegalArgumentException(field);}
        if(!v.matches("[0-9]{1,17}(\\.[0-9]{1,2})?"))throw new IllegalArgumentException(field);
        return new BigDecimal(v);
    }
    private OffsetDateTime time(HttpServletRequest r,String field){
        String v=r.getParameter(field);if(v==null)throw new IllegalArgumentException(field);
        // Ô datetime-local không có múi giờ, cửa hàng dùng giờ Việt Nam. Client cũ vẫn gửi được ISO-8601.
        return v.matches(".*(Z|[+-]\\d{2}:\\d{2})$")?OffsetDateTime.parse(v):java.time.LocalDateTime.parse(v).atZone(VN).toOffsetDateTime();
    }
    private Integer limit(HttpServletRequest r){String v=r.getParameter("usageLimit");return v==null||v.isBlank()?null:Integer.valueOf(v);}
}
