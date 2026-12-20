package com.fashionstore.service;

import com.fashionstore.dto.ProductFilter;
import com.fashionstore.dao.*;
import com.fashionstore.dto.ProductDetailView;
import com.fashionstore.model.*;
import java.sql.*;
import java.util.List;
import java.util.NoSuchElementException;

public class CatalogService {
    private final ProductDAO products = new ProductDAO();
    private final CategoryDAO categories = new CategoryDAO();
    private final ProductVariantDAO variants = new ProductVariantDAO();
    private final ProductImageDAO images = new ProductImageDAO();

    public List<Product> search(Connection c, ProductFilter filter) throws SQLException {
        return products.search(c, filter);
    }

    public ProductDetailView detail(Connection c, long id) throws SQLException {
        Product product = products.get(c, id);
        if (!product.isActive() || !categories.get(c, product.getCategoryId()).isActive())
            throw new NoSuchElementException("Product not found");
        List<ProductVariant> available = variants.list(c, id, true);
        if (available.isEmpty()) throw new NoSuchElementException("Product not found");
        return new ProductDetailView(product, available, images.list(c, id));
    }

    public ProductImage media(Connection c, long id) throws SQLException {
        ProductImage image = images.get(c, id);
        detail(c, image.getProductId());
        return image;
    }
}
