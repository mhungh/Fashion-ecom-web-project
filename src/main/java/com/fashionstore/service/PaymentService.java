package com.fashionstore.service;
import com.fashionstore.dao.*;
import com.fashionstore.enums.*;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.sql.*;
public final class PaymentService {
    private final PaymentDAO payments=new PaymentDAO();
    private final OrderDAO orders=new OrderDAO();
    private final EmailOutboxDAO emails=new EmailOutboxDAO();
    private final TransactionManager tx;
    public PaymentService(TransactionManager tx){this.tx=tx;}
    public Payment create(Connection c,long orderId,PaymentMethod method)throws SQLException{
        if(c.getAutoCommit())throw new IllegalStateException("Caller transaction required");
        Order order=orders.findByIdForUpdate(c,orderId);
        if(order==null)throw new NotFoundException("Không tìm thấy đơn hàng");
        if(order.paymentId()!=null||order.status()!=OrderStatus.PENDING)throw new ConflictException("Đơn không nhận thêm thanh toán được");
        long id=payments.insert(c,order.total(),method);payments.link(c,orderId,id);
        return payments.findByOrder(c,orderId,false);
    }
    public Payment get(long orderId){return tx.inTransaction(c->{
        if(orders.findById(c,orderId)==null)throw new NotFoundException("Không tìm thấy đơn hàng");
        return payments.findByOrder(c,orderId,false);
    });}
    // Staff verifies actual receipt out of band. A delivered order does not itself prove collection.
    public Payment recordCodCollected(long orderId,long actor){return tx.inTransaction(c->{
        Order order=orders.findByIdForUpdate(c,orderId);
        if(order==null)throw new NotFoundException("Không tìm thấy đơn hàng");
        Payment payment=payments.findByOrder(c,orderId,true);
        if(payment==null)throw new NotFoundException("Đơn chưa có thông tin thanh toán");
        if(payment.method()!=PaymentMethod.COD || order.status()!=OrderStatus.DELIVERED||payment.amount().compareTo(order.total())!=0)
            throw new ConflictException("Chỉ ghi nhận COD khi đơn đã giao và số tiền khớp");
        if(payment.status()==PaymentStatus.PAID)return payment;
        if(!payments.recordCollected(c,payment.id(),actor))
            throw new ConflictException("Khoản thanh toán không còn ở trạng thái chờ thu");
        return payments.findByOrder(c,orderId,false);
    });}
    public java.util.List<com.fashionstore.dto.RefundDue> refundDue(){
        return tx.inTransaction(payments::refundDue);
    }
    /** Nhân viên đã hoàn tiền ngoài hệ thống, ghi lại để đơn ra khỏi danh sách chờ hoàn. */
    public void recordRefund(long orderId){tx.inTransaction(c->{
        Order order=orders.findByIdForUpdate(c,orderId);
        if(order==null)throw new NotFoundException("Không tìm thấy đơn hàng");
        Payment payment=payments.findByOrder(c,orderId,true);
        if(order.status()!=OrderStatus.CANCELLED||payment==null
                ||!payments.transition(c,payment.id(),PaymentStatus.PAID,PaymentStatus.REFUNDED))
            throw new ConflictException("Chỉ ghi nhận hoàn tiền cho đơn đã hủy và đã thu tiền");
        // Xếp thư cùng giao dịch ghi REFUNDED; việc gửi do luồng nền thực hiện sau khi commit.
        emails.enqueue(c,orderId,EmailEvent.REFUNDED);
        return null;
    });}
    // Caller must already hold the order lock; same transaction as cancellation/stock release.
    public void cancelPending(Connection c,long orderId)throws SQLException{
        Payment payment=payments.findByOrder(c,orderId,true);
        if(payment==null||payment.status()==PaymentStatus.CANCELLED)return; // old orders may lack primary payment
        // VNPay đã thu tiền: giữ PAID để đơn hủy nằm trong danh sách chờ hoàn tiền.
        if(payment.method()==com.fashionstore.enums.PaymentMethod.VNPAY&&payment.status()==PaymentStatus.PAID)return;
        if(!payments.transition(c,payment.id(),PaymentStatus.PENDING,PaymentStatus.CANCELLED))
            throw new ConflictException("Đơn đã thanh toán, cần hoàn tiền hoặc đối soát trước");
    }

    /** Đơn đã giao nhưng chưa ghi nhận tiền COD. */
    public com.fashionstore.dto.PageResult<Order> waitingCod(String keyword,int page,int size){
        CatalogValidation.offset(page,size);
        CatalogValidation.optional(keyword,100,"Từ khóa");
        var filter=new com.fashionstore.dto.OrderFilter(null,keyword,com.fashionstore.dto.OrderFilter.Todo.COD_UNPAID);
        return tx.inTransaction(c->orders.search(c,filter,page,size));
    }

    // Đơn đã giao thì mới được ghi nhận tiền COD.
    public boolean delivered(long orderId){return tx.inTransaction(c->{
        Order order=orders.findById(c,orderId);
        return order!=null&&order.status()==OrderStatus.DELIVERED;
    });}
}
