package com.fashionstore.dao;

import com.fashionstore.model.ProductImage;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.*;

public final class ProductImageDAO {
    public List<ProductImage> list(Connection c,long product) throws SQLException {
        try (PreparedStatement s=c.prepareStatement("SELECT * FROM product_images WHERE product_id=? ORDER BY is_primary DESC,sort_order,id")) {
            s.setLong(1,product);
            try(ResultSet r=s.executeQuery()) {
                List<ProductImage> out=new ArrayList<>();
                while(r.next()){
                    ProductImage image=new ProductImage(); image.setId(r.getLong("id")); image.setProductId(r.getLong("product_id"));
                    image.setImageUrl(r.getString("image_url")); image.setPrimary(r.getBoolean("is_primary")); image.setSortOrder(r.getInt("sort_order")); image.setCreatedAt(r.getObject("created_at",OffsetDateTime.class)); out.add(image);
                }
                return out;
            }
        }
    }
    public void clearPrimary(Connection c,long product) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE product_images SET is_primary=false WHERE product_id=? AND is_primary")){s.setLong(1,product);s.executeUpdate();}
    }
    public long insert(Connection c,long product,String url,boolean primary,int sort) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO product_images(product_id,image_url,is_primary,sort_order) VALUES (?,?,?,?) RETURNING id")){
            s.setLong(1,product);s.setString(2,url);s.setBoolean(3,primary);s.setInt(4,sort);
            try(ResultSet r=s.executeQuery()){r.next();return r.getLong(1);}
        }
    }
    public boolean update(Connection c,long product,long id,String url,boolean primary,int sort) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE product_images SET image_url=?,is_primary=?,sort_order=? WHERE id=? AND product_id=?")){
            s.setString(1,url);s.setBoolean(2,primary);s.setInt(3,sort);s.setLong(4,id);s.setLong(5,product);return s.executeUpdate()==1;
        }
    }
    public boolean delete(Connection c,long product,long id) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("DELETE FROM product_images WHERE id=? AND product_id=?")){
            s.setLong(1,id);s.setLong(2,product);return s.executeUpdate()==1;
        }
    }
}
