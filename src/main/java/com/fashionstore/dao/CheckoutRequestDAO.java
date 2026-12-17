package com.fashionstore.dao;
import java.sql.*;
import java.util.UUID;
public final class CheckoutRequestDAO {
    public record Completed(long orderId,String reviewHash){}
    public Completed find(Connection c,long customer,UUID key)throws SQLException{
        try(var s=c.prepareStatement("SELECT order_id,review_hash FROM checkout_requests WHERE customer_id=? AND request_key=?")){
            s.setLong(1,customer);s.setObject(2,key);
            try(var r=s.executeQuery()){return r.next()?new Completed(r.getLong(1),r.getString(2)):null;}
        }
    }
    public void insert(Connection c,long customer,UUID key,long orderId,String hash)throws SQLException{
        try(var s=c.prepareStatement("INSERT INTO checkout_requests(customer_id,request_key,order_id,review_hash) VALUES (?,?,?,?)")){
            s.setLong(1,customer);s.setObject(2,key);s.setLong(3,orderId);s.setString(4,hash);s.executeUpdate();
        }
    }
}
