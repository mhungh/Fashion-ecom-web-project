package com.fashionstore.dao;
import com.fashionstore.model.Coupon;
import com.fashionstore.enums.CouponType;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.*;
public final class CouponDAO {
    public Coupon findByCode(Connection c,String code,boolean lock)throws SQLException{
        try(var s=c.prepareStatement("SELECT * FROM coupons WHERE code=?"+(lock?" FOR UPDATE":""))){
            s.setString(1,code);try(var r=s.executeQuery()){return r.next()?map(r):null;}
        }
    }
    public Coupon find(Connection c,long id,boolean lock)throws SQLException{
        try(var s=c.prepareStatement("SELECT * FROM coupons WHERE id=?"+(lock?" FOR UPDATE":""))){
            s.setLong(1,id);try(var r=s.executeQuery()){return r.next()?map(r):null;}
        }
    }
    public List<Coupon> list(Connection c)throws SQLException{
        try(var s=c.prepareStatement("SELECT * FROM coupons ORDER BY code");var r=s.executeQuery()){
            List<Coupon> result=new ArrayList<>();while(r.next())result.add(map(r));return result;
        }
    }
    public long usage(Connection c,long id)throws SQLException{
        try(var s=c.prepareStatement("SELECT count(*) FROM order_coupons WHERE coupon_id=?")){
            s.setLong(1,id);try(var r=s.executeQuery()){r.next();return r.getLong(1);}
        }
    }
    public long insert(Connection c,Coupon coupon)throws SQLException{
        try(var s=c.prepareStatement("INSERT INTO coupons(code,discount_type,discount_value,min_order_amount,max_discount,starts_at,ends_at,usage_limit,active) VALUES(?,?,?,?,?,?,?,?,?) RETURNING id")){
            bind(s,coupon);try(var r=s.executeQuery()){r.next();return r.getLong(1);}
        }
    }
    public void update(Connection c,Coupon coupon)throws SQLException{
        try(var s=c.prepareStatement("UPDATE coupons SET code=?,discount_type=?,discount_value=?,min_order_amount=?,max_discount=?,starts_at=?,ends_at=?,usage_limit=?,active=? WHERE id=?")){
            bind(s,coupon);s.setLong(10,coupon.id());if(s.executeUpdate()!=1)throw new SQLException("Coupon missing");
        }
    }
    public void link(Connection c,long order,long coupon)throws SQLException{
        try(var s=c.prepareStatement("INSERT INTO order_coupons(order_id,coupon_id) VALUES (?,?)")){
            s.setLong(1,order);s.setLong(2,coupon);s.executeUpdate();
        }
    }
    private void bind(PreparedStatement s,Coupon x)throws SQLException{
        s.setString(1,x.code());s.setString(2,x.type().name());s.setBigDecimal(3,x.value());
        s.setBigDecimal(4,x.minOrderAmount());s.setBigDecimal(5,x.maxDiscount());
        s.setObject(6,x.startsAt());s.setObject(7,x.endsAt());s.setObject(8,x.usageLimit(),Types.INTEGER);s.setBoolean(9,x.active());
    }
    private Coupon map(ResultSet r)throws SQLException{
        return new Coupon(r.getLong("id"),r.getString("code"),CouponType.valueOf(r.getString("discount_type")),
            r.getBigDecimal("discount_value"),r.getBigDecimal("min_order_amount"),r.getBigDecimal("max_discount"),
            r.getObject("starts_at",OffsetDateTime.class),r.getObject("ends_at",OffsetDateTime.class),
            r.getObject("usage_limit",Integer.class),r.getBoolean("active"));
    }
}
