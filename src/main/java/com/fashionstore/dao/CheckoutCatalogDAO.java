package com.fashionstore.dao;
import com.fashionstore.service.OrderService.CanonicalLine;
import com.fashionstore.exception.*;
import java.sql.*;
public final class CheckoutCatalogDAO {
    public CanonicalLine current(Connection c,long variant,int quantity,boolean lock)throws SQLException{
        // Parent then variant; aligned with InventoryItemDAO and ProductService.
        String name;
        try(var s=c.prepareStatement("SELECT p.name,p.active FROM products p JOIN product_variants v ON v.product_id=p.id WHERE v.id=?"+(lock?" FOR SHARE OF p":""))){
            s.setLong(1,variant);try(var r=s.executeQuery()){
                if(!r.next()||!r.getBoolean("active"))throw new ConflictException("Product is no longer available");
                name=r.getString("name");
            }
        }
        try(var s=c.prepareStatement("SELECT sku,color,size,price,active FROM product_variants WHERE id=?"+(lock?" FOR SHARE":""))){
            s.setLong(1,variant);try(var r=s.executeQuery()){
                if(!r.next()||!r.getBoolean("active"))throw new ConflictException("Variant is no longer available");
                return new CanonicalLine(variant,r.getString("sku"),name,r.getString("color"),r.getString("size"),r.getBigDecimal("price"),quantity);
            }
        }
    }
}
