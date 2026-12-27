package com.fashionstore.dao;

import com.fashionstore.model.Product;
import com.fashionstore.dto.*;
import java.sql.*;
import java.util.*;

public final class ProductDAO {
    public List<Product> list(Connection c,int limit,int offset) throws SQLException {
        try (PreparedStatement s=c.prepareStatement("SELECT * FROM products ORDER BY id DESC LIMIT ? OFFSET ?")) {
            s.setInt(1,limit); s.setInt(2,offset);
            try(ResultSet r=s.executeQuery()) {
                List<Product> out=new ArrayList<>(); while(r.next()) out.add(map(r)); return out;
            }
        }
    }
    public Product find(Connection c,long id,boolean lock) throws SQLException {
        try (PreparedStatement s=c.prepareStatement("SELECT * FROM products WHERE id=?" + (lock?" FOR UPDATE":""))) {
            s.setLong(1,id);
            try(ResultSet r=s.executeQuery()) { return r.next()?map(r):null; }
        }
    }
    public long insert(Connection c,long category,String name,String text,boolean active) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO products(category_id,name,description,active) VALUES (?,?,?,?) RETURNING id")) {
            bind(s,category,name,text,active);
            try(ResultSet r=s.executeQuery()) { r.next(); return r.getLong(1); }
        }
    }
    public boolean update(Connection c,long id,long category,String name,String text,boolean active) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE products SET category_id=?,name=?,description=?,active=? WHERE id=?")) {
            bind(s,category,name,text,active); s.setLong(5,id); return s.executeUpdate()==1;
        }
    }
    private void bind(PreparedStatement s,long category,String name,String text,boolean active) throws SQLException {
        s.setLong(1,category); s.setString(2,name); s.setString(3,text); s.setBoolean(4,active);
    }
    public List<CatalogProduct> catalog(Connection c,String query,Long category,int limit,int offset) throws SQLException {
        String sql="""
          SELECT p.id,p.name,c.name AS category_name, mins.price, img.image_url
          FROM products p JOIN categories c ON c.id=p.category_id
          JOIN LATERAL (SELECT min(price) AS price FROM product_variants v WHERE v.product_id=p.id AND v.active) mins
            ON mins.price IS NOT NULL
          LEFT JOIN LATERAL (SELECT image_url FROM product_images i WHERE i.product_id=p.id ORDER BY is_primary DESC,sort_order,id LIMIT 1) img ON true
          WHERE p.active AND (strpos(lower(p.name),lower(?))>0 OR strpos(lower(p.description),lower(?))>0 OR ?='')
          """ + (category==null?"":" AND p.category_id=? ") + " ORDER BY p.name,p.id LIMIT ? OFFSET ?";
        try(PreparedStatement s=c.prepareStatement(sql)) {
            int i=1; s.setString(i++,query); s.setString(i++,query); s.setString(i++,query);
            if(category!=null) s.setLong(i++,category);
            s.setInt(i++,limit); s.setInt(i,offset);
            try(ResultSet r=s.executeQuery()) {
                List<CatalogProduct> out=new ArrayList<>();
                while(r.next()) out.add(new CatalogProduct(r.getLong("id"),r.getString("name"),r.getString("category_name"),r.getBigDecimal("price"),r.getString("image_url")));
                return out;
            }
        }
    }
    private Product map(ResultSet r) throws SQLException {
        Product p=new Product(); p.setId(r.getLong("id")); p.setCategoryId(r.getLong("category_id"));
        p.setName(r.getString("name")); p.setDescription(r.getString("description")); p.setActive(r.getBoolean("active")); return p;
    }

    /** Danh sách cho trang quản trị: kèm danh mục, ảnh đại diện, giá thấp nhất và số biến thể. */
    public PageResult<AdminProduct> search(Connection c,String keyword,int page,int size) throws SQLException {
        SearchSql sql=new SearchSql();
        if(!keyword.isEmpty()) sql.and("strpos(lower(p.name),lower(?))>0 OR EXISTS (SELECT 1 FROM product_variants v "
            +"WHERE v.product_id=p.id AND strpos(lower(v.sku),lower(?))>0)",keyword,keyword);
        long total=sql.count(c,"products p");
        int current=PageResult.clamp(page,total,size);
        try(PreparedStatement s=c.prepareStatement("""
            SELECT p.id,p.name,p.active,c.name AS category_name,
              (SELECT min(price) FROM product_variants v WHERE v.product_id=p.id) AS price,
              (SELECT count(*) FROM product_variants v WHERE v.product_id=p.id) AS variants,
              (SELECT image_url FROM product_images i WHERE i.product_id=p.id ORDER BY is_primary DESC,sort_order,id LIMIT 1) AS image_url
            FROM products p JOIN categories c ON c.id=p.category_id
            """+sql.where()+" ORDER BY p.id DESC LIMIT ? OFFSET ?")) {
            sql.bind(s,size,(long)(current-1)*size);
            try(ResultSet r=s.executeQuery()) {
                List<AdminProduct> out=new ArrayList<>();
                while(r.next()) out.add(new AdminProduct(r.getLong("id"),r.getString("name"),r.getString("category_name"),
                    r.getBoolean("active"),r.getBigDecimal("price"),r.getInt("variants"),r.getString("image_url")));
                return new PageResult<>(out,total,current,size);
            }
        }
    }
}
