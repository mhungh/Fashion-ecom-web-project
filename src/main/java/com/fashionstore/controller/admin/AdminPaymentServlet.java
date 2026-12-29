package com.fashionstore.controller.admin;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.exception.BusinessException;
import com.fashionstore.service.PaymentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
@WebServlet("/api/admin/payments")
public final class AdminPaymentServlet extends HttpServlet {
    private PaymentService service;
    @Override public void init()throws ServletException{service=new PaymentService(ServletSupport.transactionManager(getServletContext()));}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        AdminApiSupport.actor(r);
        try{
            if(r.getParameter("orderId")!=null){
                long id=ServletSupport.positiveLong(r,"orderId");
                r.setAttribute("orderId",id);r.setAttribute("payment",service.get(id));
                r.setAttribute("delivered",service.delivered(id));
            }
            render(r,w,200,null);
        }catch(BusinessException e){render(r,w,e.status(),e.getMessage());}
        catch(IllegalArgumentException e){render(r,w,400,e.getMessage());}
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        var actor=AdminApiSupport.actor(r);
        try{
            String action=r.getParameter("action");
            if(!"collect".equals(action)&&!"refund".equals(action))throw new IllegalArgumentException("Thao tác không hợp lệ");
            long id=ServletSupport.positiveLong(r,"orderId");
            if("refund".equals(action))service.recordRefund(id);
            else service.recordCodCollected(id,actor.staffId());
            ServletSupport.redirect(r,w,"/api/admin/payments?orderId="+id);
        }catch(BusinessException e){render(r,w,e.status(),e.getMessage());}
        catch(IllegalArgumentException e){render(r,w,400,e.getMessage());}
    }
    private void render(HttpServletRequest r,HttpServletResponse w,int status,String error)throws IOException,ServletException{
        w.setStatus(status);w.setHeader("Cache-Control","no-store");
        r.setAttribute("error",error);r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
        AdminApiSupport.dates(r);r.setAttribute("refunds",service.refundDue());r.setAttribute("waiting",service.waitingCod(r.getParameter("q"),page(r),20));
        r.getRequestDispatcher("/WEB-INF/views/admin/commerce/payment.jsp").forward(r,w);
    }
    // Trang sai định dạng thì về trang đầu, vì hàm này cũng chạy khi đang hiển thị lỗi khác.
    private int page(HttpServletRequest r){
        String raw=r.getParameter("page");
        return raw!=null&&raw.matches("[1-9][0-9]{0,3}")?Integer.parseInt(raw):1;
    }
}
