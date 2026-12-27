package com.fashionstore.controller.payment;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.integration.VnPay;
import com.fashionstore.service.VnPayService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;

@WebServlet({"/payment/vnpay/ipn","/payment/vnpay/return"})
public final class VnPayServlet extends HttpServlet {
    private VnPayService service;
    private static final Map<String,String> MESSAGES = Map.of("00","Confirm Success","01","Không tìm thấy đơn hàng",
            "02","Order already confirmed","04","Invalid amount","97","Invalid signature","99","Check transaction");

    @Override public void init() throws ServletException {
        service = new VnPayService(ServletSupport.transactionManager(getServletContext()),new VnPay(System.getenv()));
    }

    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w) throws IOException {
        w.setHeader("Cache-Control","no-store");
        Map<String,String> p = new HashMap<>();
        for (var entry : r.getParameterMap().entrySet()) {
            if (!entry.getKey().matches("vnp_[A-Za-z0-9_]+") || entry.getValue().length!=1) {
                p.clear();
                break;
            }
            p.put(entry.getKey(),entry.getValue()[0]);
        }
        // Trình duyệt chỉ được chuyển tới trang kết quả có kiểm tra chủ đơn.
        if (r.getServletPath().endsWith("/return")) {
            Long id = service.returnedOrder(p);
            if (id==null) ServletSupport.text(w,400,"Invalid VNPay return");
            else ServletSupport.redirect(r,w,"/customer/checkout-result?id="+id);
            return;
        }
        String code;
        try { code = service.notifyPayment(p); }
        catch (RuntimeException e) { log("VNPay IPN failed",e); code="99"; }
        w.setContentType("application/json;charset=UTF-8");
        w.getWriter().printf("{\"RspCode\":\"%s\",\"Message\":\"%s\"}",code,MESSAGES.get(code));
    }
}
