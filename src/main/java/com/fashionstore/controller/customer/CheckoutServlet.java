package com.fashionstore.controller.customer;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.dto.CheckoutRequest;
import com.fashionstore.exception.BusinessException;
import com.fashionstore.service.CheckoutService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import com.fashionstore.integration.VnPay;
import com.fashionstore.enums.*;

@WebServlet("/customer/checkout")
public final class CheckoutServlet extends HttpServlet {
    private CheckoutService service;
    private final VnPay gateway = new VnPay(System.getenv());
    @Override public void init()throws ServletException{service=new CheckoutService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        w.setHeader("Cache-Control","no-store");
        long customer=AuthServletSupport.getCustomerId(r);
        if(customer==0){ServletSupport.text(w,401,"Authentication required");return;}
        form(r,w,customer,200,null);
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        r.setCharacterEncoding("UTF-8");w.setHeader("Cache-Control","no-store");
        long customer=AuthServletSupport.getCustomerId(r);
        if(customer==0){ServletSupport.text(w,401,"Authentication required");return;}
        if(!AuthServletSupport.validCsrf(r)){ServletSupport.text(w,403,"Invalid CSRF token");return;}
        try{
            String action=r.getParameter("action");
            String method = r.getParameter("method");
            if (!"COD".equals(method) && !("VNPAY".equals(method) && gateway.enabled()))
                throw new IllegalArgumentException("Phương thức thanh toán chưa được bật");

            if("preview".equals(action)){
                var draft=read(r,null);
                var review=service.preview(customer,draft);
                r.setAttribute("review",review);
                r.setAttribute("paymentMethod",draft.method());
                r.setAttribute("requestKey",UUID.randomUUID().toString());
                r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
                r.getRequestDispatcher("/WEB-INF/views/customer/checkout-review.jsp").forward(r,w);
            }else if("place".equals(action)){
                UUID key=UUID.fromString(r.getParameter("requestKey")==null?"":r.getParameter("requestKey"));
                var request = read(r,key);
                long id=service.place(customer,request);
                if ("VNPAY".equals(method)) {
                    var payment = service.receipt(customer,id).payment();
                    if (payment.method()==PaymentMethod.VNPAY && payment.status()==PaymentStatus.PENDING
                            && payment.createdAt().toInstant().plusSeconds(900).isAfter(java.time.Instant.now())) {
                        w.setStatus(303);
                        w.setHeader("Location",gateway.url(payment,r.getRemoteAddr()));
                        return;
                    }
                }
                ServletSupport.redirect(r,w,"/customer/checkout-result?id="+id);
            }else throw new IllegalArgumentException("Thao tác đặt hàng không hợp lệ");
        }catch(BusinessException e){form(r,w,customer,e.status(),e.getMessage());}
        catch(IllegalArgumentException e){form(r,w,customer,400,e.getMessage());}
        // Unknown DB/server errors go to the error filter. Retry the original confirmation (same key).
    }
    private CheckoutRequest read(HttpServletRequest r,UUID key){
        return new CheckoutRequest(ServletSupport.positiveLong(r,"addressId"),
            r.getParameter("recipientName"),r.getParameter("recipientPhone"),r.getParameter("couponCode"),
            key,r.getParameter("reviewHash"),PaymentMethod.valueOf(r.getParameter("method")));
    }
    private void form(HttpServletRequest r,HttpServletResponse w,long customer,int status,String error)throws IOException,ServletException{
        w.setStatus(status);
        r.setAttribute("paymentMethods", gateway.enabled() ? PaymentMethod.values() : new PaymentMethod[]{PaymentMethod.COD});
        r.setAttribute("form",service.form(customer));
        r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
        r.setAttribute("error",error);
        r.getRequestDispatcher("/WEB-INF/views/customer/checkout.jsp").forward(r,w);
    }
}
