package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.dto.*;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.math.BigDecimal;
import java.sql.*;
import java.util.List;

public final class ProductService {
    private final TransactionManager tx;
    private final ProductDAO products=new ProductDAO();
    private final CategoryDAO categories=new CategoryDAO();
    private final ProductVariantDAO variants=new ProductVariantDAO();
    private final ProductImageDAO images=new ProductImageDAO();
    private final InventoryItemDAO inventory=new InventoryItemDAO();

    public ProductService(TransactionManager tx){this.tx=tx;}
    public List<Product> list(int page,int size){
        int offset=CatalogValidation.offset(page,size);
        return tx.inTransaction(c->products.list(c,size,offset));
    }
    public Product get(long productId){
        CatalogValidation.id(productId);
        return tx.inTransaction(c->requireProduct(c,productId,false));
    }
    public long saveProduct(Long id,long categoryId,String name,String description,boolean active){
        if(id!=null)CatalogValidation.id(id);
        CatalogValidation.id(categoryId);
        String n=CatalogValidation.required(name,255,"Tên sản phẩm"), d=CatalogValidation.optional(description,10000,"Mô tả");
        return tx.inTransaction(c->{
            if(categories.find(c,categoryId)==null)throw new NotFoundException("Không tìm thấy danh mục");
            if(id==null)return products.insert(c,categoryId,n,d,active);
            if(!products.update(c,id,categoryId,n,d,active))throw new NotFoundException("Không tìm thấy sản phẩm");
            return id;
        });
    }
    public List<VariantStock> variants(long productId){
        CatalogValidation.id(productId);
        return tx.inTransaction(c->{requireProduct(c,productId,false);return variants.list(c,productId,false);});
    }
    public long saveVariant(Long id,long productId,String sku,String name,String size,String color,BigDecimal price,boolean active){
        CatalogValidation.id(productId); if(id!=null)CatalogValidation.id(id);
        String code=CatalogValidation.sku(sku), n=CatalogValidation.required(name,255,"Tên biến thể");
        String s=CatalogValidation.required(size,100,"Size"), col=CatalogValidation.required(color,100,"Màu");
        BigDecimal amount=CatalogValidation.price(price);
        return tx.inTransaction(c->{
            requireProduct(c,productId,true);
            try {
                if(id==null){
                    long variantId=variants.insert(c,productId,code,n,s,col,amount,active);
                    inventory.create(c,variantId,code); // same transaction, zero stock
                    return variantId;
                }
                ProductVariant existing=variants.find(c,id);
                if(existing==null||existing.getProductId()!=productId)throw new NotFoundException("Không tìm thấy biến thể");
                if(!existing.getSku().equals(code))throw new ValidationException("Không đổi được SKU, hãy tạo biến thể mới");
                if(!variants.update(c,productId,id,n,s,col,amount,active))throw new NotFoundException("Không tìm thấy biến thể");
                return id;
            }catch(SQLException e){
                if("23505".equals(e.getSQLState()))throw new ConflictException("SKU hoặc cặp size/màu đã tồn tại");
                throw e;
            }
        });
    }
    public List<ProductImage> images(long productId){
        CatalogValidation.id(productId);
        return tx.inTransaction(c->{requireProduct(c,productId,false);return images.list(c,productId);});
    }
    public long saveImage(Long id,long productId,String url,boolean primary,int sort){
        CatalogValidation.id(productId); if(id!=null)CatalogValidation.id(id);
        String address=CatalogValidation.imageUrl(url); CatalogValidation.sort(sort);
        return tx.inTransaction(c->{
            // Serialize all image mutations for a product; DB partial unique index is the backstop.
            requireProduct(c,productId,true);
            if(primary)images.clearPrimary(c,productId);
            if(id==null)return images.insert(c,productId,address,primary,sort);
            if(!images.update(c,productId,id,address,primary,sort))throw new NotFoundException("Không tìm thấy ảnh");
            return id;
        });
    }
    public void deleteImage(long productId,long id){
        CatalogValidation.id(productId); CatalogValidation.id(id);
        tx.inTransaction(c->{requireProduct(c,productId,true);
            if(!images.delete(c,productId,id))throw new NotFoundException("Không tìm thấy ảnh");return null;});
    }
    private Product requireProduct(Connection c,long id,boolean lock)throws SQLException{
        Product p=products.find(c,id,lock);
        if(p==null)throw new NotFoundException("Không tìm thấy sản phẩm");
        return p;
    }

    public PageResult<AdminProduct> search(String keyword,int page,int size){
        CatalogValidation.offset(page,size);
        String word=CatalogValidation.optional(keyword,100,"Từ khóa");
        return tx.inTransaction(c->products.search(c,word,page,size));
    }
}
