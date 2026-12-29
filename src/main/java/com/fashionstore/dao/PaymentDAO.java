package com.fashionstore.dao;
import com.fashionstore.enums.*;
import com.fashionstore.model.Payment;
import java.math.BigDecimal;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.UUID;
public final class PaymentDAO {
    public long insert(Connection c,BigDecimal total,PaymentMethod method)throws SQLException{
        try(var s=c.prepareStatement("INSERT INTO payments(method,status,amount,transaction_reference) VALUES(?,'PENDING',?,?) RETURNING id")){
            s.setString(1,method.name());
            s.setBigDecimal(2,total);
            s.setString(3,method==PaymentMethod.COD ? "COD-"+UUID.randomUUID() : UUID.randomUUID().toString().replace("-",""));
            try(var r=s.executeQuery()){r.next();return r.getLong(1);}
        }
    }
    public Long orderForReference(Connection c, String ref) throws SQLException {
        String sql = "SELECT o.id FROM orders o JOIN payments p ON o.payment_id=p.id " +
                     "WHERE p.method='VNPAY' AND p.transaction_reference=?";
        try(var s=c.prepareStatement(sql)){
            s.setString(1,ref);
            try(var r=s.executeQuery()){return r.next()?r.getLong(1):null;}
        }
    }

    public void paidOnline(Connection c,long id,String number) throws SQLException {
        String sql="UPDATE payments SET status='PAID', vnp_transaction_no=?, collected_at=now(), updated_at=now() "+
                   "WHERE id=? AND method='VNPAY' AND status='PENDING'";
        try(var s=c.prepareStatement(sql)){
            s.setString(1,number);
            s.setLong(2,id);
            if(s.executeUpdate()!=1) throw new SQLException("Payment changed");
        }
    }

    /** Khoản đã đóng vì hủy đơn nhưng tiền vẫn về. Đơn giữ CANCELLED, khoản thành PAID để hoàn. */
    public void paidAfterCancel(Connection c,long id,String number) throws SQLException {
        String sql="UPDATE payments SET status='PAID', vnp_transaction_no=?, collected_at=now(), updated_at=now() "+
                   "WHERE id=? AND method='VNPAY' AND status='CANCELLED'";
        try(var s=c.prepareStatement(sql)){
            s.setString(1,number);
            s.setLong(2,id);
            if(s.executeUpdate()!=1) throw new SQLException("Payment changed");
        }
    }

    public java.util.List<com.fashionstore.dto.RefundDue> refundDue(Connection c) throws SQLException {
        String sql="SELECT o.id,o.order_number,o.recipient_name,o.recipient_phone,p.amount,p.vnp_transaction_no,p.collected_at "+
                   "FROM orders o JOIN payments p ON p.id=o.payment_id "+
                   "WHERE o.status='CANCELLED' AND p.status='PAID' ORDER BY p.collected_at";
        try(var s=c.prepareStatement(sql);var r=s.executeQuery()){
            var rows=new java.util.ArrayList<com.fashionstore.dto.RefundDue>();
            while(r.next())rows.add(new com.fashionstore.dto.RefundDue(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),
                    r.getBigDecimal(5),r.getString(6),r.getObject(7,OffsetDateTime.class)));
            return rows;
        }
    }

    public void link(Connection c,long orderId,long paymentId)throws SQLException{
        try(var s=c.prepareStatement("INSERT INTO order_payments(payment_id,order_id) VALUES (?,?)")){
            s.setLong(1,paymentId);s.setLong(2,orderId);s.executeUpdate();
        }
        try(var s=c.prepareStatement("UPDATE orders SET payment_id=? WHERE id=? AND payment_id IS NULL")){
            s.setLong(1,paymentId);s.setLong(2,orderId);if(s.executeUpdate()!=1)throw new SQLException("Order payment already linked");
        }
    }
    public Payment findByOrder(Connection c,long orderId,boolean lock)throws SQLException{
        String sql="SELECT p.* FROM orders o JOIN payments p ON p.id=o.payment_id WHERE o.id=?"+(lock?" FOR UPDATE OF p":"");
        try(var s=c.prepareStatement(sql)){
            s.setLong(1,orderId);try(var r=s.executeQuery()){
                return r.next()?new Payment(r.getLong("id"),PaymentMethod.valueOf(r.getString("method")),
                    PaymentStatus.valueOf(r.getString("status")),r.getBigDecimal("amount"),r.getString("transaction_reference"),
                    r.getObject("created_at",OffsetDateTime.class),r.getObject("updated_at",OffsetDateTime.class),
                    r.getObject("collected_by_staff_id",Long.class),r.getObject("collected_at",OffsetDateTime.class)):null;
            }
        }
    }
    public boolean recordCollected(Connection c,long id,long actor)throws SQLException{
        try(var s=c.prepareStatement("UPDATE payments SET status='PAID',updated_at=now(),collected_at=now(),collected_by_staff_id=? WHERE id=? AND method='COD' AND status='PENDING'")){
            s.setLong(1,actor);s.setLong(2,id);return s.executeUpdate()==1;
        }
    }
    public boolean transition(Connection c,long id,PaymentStatus from,PaymentStatus to)throws SQLException{
        try(var s=c.prepareStatement("UPDATE payments SET status=?,updated_at=now() WHERE id=? AND status=?")){
            s.setString(1,to.name());s.setLong(2,id);s.setString(3,from.name());return s.executeUpdate()==1;
        }
    }
}
