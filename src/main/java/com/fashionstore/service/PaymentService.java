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
    private final TransactionManager tx;
    public PaymentService(TransactionManager tx){this.tx=tx;}
    public Payment create(Connection c,long orderId,PaymentMethod method)throws SQLException{
        if(c.getAutoCommit())throw new IllegalStateException("Caller transaction required");
        Order order=orders.findByIdForUpdate(c,orderId);
        if(order==null)throw new NotFoundException("Order not found");
        if(order.paymentId()!=null||order.status()!=OrderStatus.PENDING)throw new ConflictException("Order cannot receive new payment");
        long id=payments.insert(c,order.total(),method);payments.link(c,orderId,id);
        return payments.findByOrder(c,orderId,false);
    }
    public Payment get(long orderId){return tx.inTransaction(c->{
        if(orders.findById(c,orderId)==null)throw new NotFoundException("Order not found");
        return payments.findByOrder(c,orderId,false);
    });}
    // Staff verifies actual receipt out of band. A delivered order does not itself prove collection.
    public Payment recordCodCollected(long orderId,long actor){return tx.inTransaction(c->{
        Order order=orders.findByIdForUpdate(c,orderId);
        if(order==null)throw new NotFoundException("Order not found");
        Payment payment=payments.findByOrder(c,orderId,true);
        if(payment==null)throw new NotFoundException("Payment not found");
        if(payment.method()!=PaymentMethod.COD || order.status()!=OrderStatus.DELIVERED||payment.amount().compareTo(order.total())!=0)
            throw new ConflictException("COD can be collected only for a delivered matching order");
        if(payment.status()==PaymentStatus.PAID)return payment;
        if(!payments.recordCollected(c,payment.id(),actor))
            throw new ConflictException("Payment is not pending");
        return payments.findByOrder(c,orderId,false);
    });}
    // Caller must already hold the order lock; same transaction as cancellation/stock release.
    public void cancelPending(Connection c,long orderId)throws SQLException{
        Payment payment=payments.findByOrder(c,orderId,true);
        if(payment==null||payment.status()==PaymentStatus.CANCELLED)return; // old orders may lack primary payment
        if(!payments.transition(c,payment.id(),PaymentStatus.PENDING,PaymentStatus.CANCELLED))
            throw new ConflictException("Payment requires explicit refund or reconciliation");
    }
}
