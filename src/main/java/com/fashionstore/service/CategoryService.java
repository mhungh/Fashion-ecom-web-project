package com.fashionstore.service;

import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.exception.*;
import com.fashionstore.model.Category;
import com.fashionstore.util.TransactionManager;
import java.sql.SQLException;
import java.util.List;

public final class CategoryService {
    private final TransactionManager tx;
    private final CategoryDAO dao=new CategoryDAO();
    public CategoryService(TransactionManager tx){this.tx=tx;}
    public List<Category> list(boolean activeOnly){return tx.inTransaction(c->dao.list(c,activeOnly));}
    public long save(Long id,String rawName,boolean active) {
        String name=CatalogValidation.required(rawName,150,"category name");
        if(id!=null)CatalogValidation.id(id);
        return tx.inTransaction(c->{
            try {
                if(id==null)return dao.insert(c,name,active);
                if(!dao.update(c,id,name,active))throw new NotFoundException("Category not found");
                return id;
            } catch(SQLException e){
                if("23505".equals(e.getSQLState()))throw new ConflictException("Category name already exists");
                throw e;
            }
        });
    }
}
