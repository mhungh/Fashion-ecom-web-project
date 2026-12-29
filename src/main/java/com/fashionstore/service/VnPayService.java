package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.enums.*;
import com.fashionstore.integration.VnPay;
import com.fashionstore.util.TransactionManager;
import java.util.Map;

public final class VnPayService {
    private final TransactionManager tx;
    private final VnPay gateway;
    private final PaymentDAO payments = new PaymentDAO();
    private final OrderDAO orders = new OrderDAO();
    private final EmailOutboxDAO emails = new EmailOutboxDAO();

    public VnPayService(TransactionManager tx, VnPay gateway) {
        this.tx = tx;
        this.gateway = gateway;
    }

    public Long returnedOrder(Map<String,String> p) {
        if (!gateway.valid(p)) return null;
        return tx.inTransaction(c -> payments.orderForReference(c, p.get("vnp_TxnRef")));
    }

    public String notifyPayment(Map<String,String> p) {
        if (!gateway.valid(p)) return "97";
        return tx.inTransaction(c -> {
            Long id = payments.orderForReference(c,p.get("vnp_TxnRef"));
            if (id == null) return "01";
            // Khóa đơn rồi mới khóa khoản thanh toán, cùng thứ tự với luồng hủy đơn.
            var order = orders.findByIdForUpdate(c,id);
            var payment = payments.findByOrder(c,id,true);
            if (!payment.transactionReference().equals(p.get("vnp_TxnRef"))) return "01";
            if (order.total().compareTo(payment.amount()) != 0 ||
                    !payment.amount().movePointRight(2).toBigIntegerExact().toString().equals(p.get("vnp_Amount")))
                return "04";
            // Đơn đã hủy nhưng cổng báo đã thu tiền: phải ghi nhận để còn hoàn cho khách.
            boolean paidAfterCancel = order.status()==OrderStatus.CANCELLED && payment.status()==PaymentStatus.CANCELLED;
            if (paidAfterCancel) {
                String number = p.getOrDefault("vnp_TransactionNo","");
                if (!"00".equals(p.get("vnp_ResponseCode")) || !"00".equals(p.get("vnp_TransactionStatus"))) return "02";
                if (!number.matches("[0-9]{1,64}")) return "99";
                payments.paidAfterCancel(c,payment.id(),number);
                return "00";
            }
            if (payment.status()!=PaymentStatus.PENDING || order.status()!=OrderStatus.PENDING) return "02";
            String code = p.get("vnp_ResponseCode"), status = p.get("vnp_TransactionStatus");
            if ("00".equals(code) && "00".equals(status)) {
                String number = p.getOrDefault("vnp_TransactionNo","");
                if (!number.matches("[0-9]{1,64}")) return "99";
                payments.paidOnline(c,payment.id(),number);
                // Xếp thư cùng giao dịch ghi PAID: cả hai cùng thành công hoặc cùng hủy.
                emails.enqueue(c,id,EmailEvent.PAID);
            } else if ("02".equals(status) && code!=null && !"00".equals(code)) {
                // Chỉ hủy khi cổng báo thất bại cuối cùng. Trạng thái chưa rõ cần đối soát.
                StaffServices.orders(tx).cancel(c,order,null,"VNPay sandbox failed");
            } else return "99";
            return "00";
        });
    }
}
