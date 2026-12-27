package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.dto.*;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.sql.*;
import java.util.*;

public final class CatalogService implements CartService.CatalogAccess {
    private final TransactionManager tx;
    private final ProductDAO products=new ProductDAO();
    private final CategoryDAO categories=new CategoryDAO();
    private final ProductVariantDAO variants=new ProductVariantDAO();
    private final ProductImageDAO images=new ProductImageDAO();
    private final InventoryItemDAO inventory=new InventoryItemDAO();
    public CatalogService(TransactionManager tx){this.tx=tx;}

    public record Page(List<CatalogProduct> items,List<Category> categories,boolean hasNext){}
    public record Detail(Product product,List<VariantStock> variants,List<ProductImage> images){}

    public Page page(String query,Long category,int page,int size){
        String q=CatalogValidation.optional(query,150,"Từ khóa");
        if(category!=null)CatalogValidation.id(category);
        int offset=CatalogValidation.offset(page,size);
        return tx.inTransaction(c->{
            List<CatalogProduct> all=products.catalog(c,q,category,size+1,offset);
            return new Page(List.copyOf(all.subList(0,Math.min(size,all.size()))),categories.list(c,true),all.size()>size);
        });
    }
    public Detail detail(long id){
        CatalogValidation.id(id);
        return tx.inTransaction(c->{
            Product p=products.find(c,id,false);
            if(p==null||!p.isActive())throw new NotFoundException("Không tìm thấy sản phẩm");
            List<VariantStock> vs=variants.list(c,id,true);
            if(vs.isEmpty())throw new NotFoundException("Không tìm thấy sản phẩm");
            return new Detail(p,vs,images.list(c,id));
        });
    }
    // Cart reads inactive variants so existing items can be displayed/removed; add/update validates active.
    @Override public ProductVariant findById(Connection c,long variantId)throws SQLException{return variants.find(c,variantId);}
    @Override public int availableQuantity(Connection c,long variantId)throws SQLException{
        InventoryItem item=inventory.findByVariant(c,variantId);
        return item==null?0:item.available();
    }
}
