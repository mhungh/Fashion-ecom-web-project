package com.fashionstore.dao;

import com.fashionstore.model.ProductVariant;
import com.fashionstore.dto.VariantStock;
import java.sql.*;
import java.math.BigDecimal;
import java.util.*;

public final class ProductVariantDAO {
    private static final String FIELDS="v.id,v.product_id,v.sku,v.variant_name,v.size,v.color,v.price,v.active";
    public ProductVariant find(Connection c,long id) throws SQLException {
        // Effective active for cart: disabled parent makes a variant unavailable, but still readable.
        try(PreparedStatement s=c.prepareStatement("SELECT "+FIELDS+",p.active AS parent_active FROM product_variants v JOIN products p ON p.id=v.product_id WHERE v.id=?")) {
            s.setLong(1,id);
            try(ResultSet r=s.executeQuery()) {
                if(!r.next()) return null;
                ProductVariant v=map(r); v.setActive(v.isActive() && r.getBoolean("parent_active")); return v;
            }
        }
    }
    public List<VariantStock> list(Connection c,long productId,boolean activeOnly) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT "+FIELDS+",COALESCE(i.on_hand-i.reserved,0) AS available FROM product_variants v LEFT JOIN inventory_items i ON i.variant_id=v.id WHERE v.product_id=?"
                +(activeOnly?" AND v.active":"")+" ORDER BY v.color,v.size,v.id")) {
            s.setLong(1,productId);
            try(ResultSet r=s.executeQuery()) {
                List<VariantStock> out=new ArrayList<>();
                while(r.next()) out.add(new VariantStock(map(r),r.getInt("available"))); return out;
            }
        }
    }
    public long insert(Connection c,long product,String sku,String name,String size,String color,BigDecimal price,boolean active) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO product_variants(product_id,sku,variant_name,size,color,price,active) VALUES (?,?,?,?,?,?,?) RETURNING id")) {
            s.setLong(1,product); s.setString(2,sku); bind(s,3,name,size,color,price,active);
            try(ResultSet r=s.executeQuery()) { r.next(); return r.getLong(1); }
        }
    }
    public boolean update(Connection c,long product,long id,String name,String size,String color,BigDecimal price,boolean active) throws SQLException {
        // SKU and product association are immutable after creation to preserve stock/order references.
        try(PreparedStatement s=c.prepareStatement("UPDATE product_variants SET variant_name=?,size=?,color=?,price=?,active=? WHERE id=? AND product_id=?")) {
            bind(s,1,name,size,color,price,active); s.setLong(6,id); s.setLong(7,product); return s.executeUpdate()==1;
        }
    }
    private void bind(PreparedStatement s,int i,String name,String size,String color,BigDecimal price,boolean active) throws SQLException {
        s.setString(i++,name); s.setString(i++,size); s.setString(i++,color); s.setBigDecimal(i++,price); s.setBoolean(i,active);
    }
    private ProductVariant map(ResultSet r) throws SQLException {
        ProductVariant v=new ProductVariant(); v.setId(r.getLong("id")); v.setProductId(r.getLong("product_id")); v.setSku(r.getString("sku"));
        v.setVariantName(r.getString("variant_name")); v.setSize(r.getString("size")); v.setColor(r.getString("color")); v.setPrice(r.getBigDecimal("price")); v.setActive(r.getBoolean("active")); return v;
    }
}
