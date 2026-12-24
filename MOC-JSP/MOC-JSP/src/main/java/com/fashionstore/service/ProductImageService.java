package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.model.ProductImage;
import java.sql.*;
import java.util.List;

public class ProductImageService {
    private final ProductDAO products = new ProductDAO();
    private final ProductImageDAO images = new ProductImageDAO();

    public long add(Connection c, long productId, String filename, int order) throws SQLException {
        products.lock(c, productId);
        boolean first = images.list(c, productId).isEmpty();
        return images.create(c, productId, filename, order, first);
    }

    private ProductImage lockOwner(Connection c, long id) throws SQLException {
        products.lock(c, images.get(c, id).getProductId());
        return images.get(c, id);
    }

    public void update(Connection c, long id, int order, boolean makePrimary) throws SQLException {
        ProductImage image = lockOwner(c, id);
        images.update(c, id, order);
        if (makePrimary) images.makePrimary(c, image.getProductId(), id);
    }

    public String delete(Connection c, long id) throws SQLException {
        ProductImage image = lockOwner(c, id);
        images.delete(c, id);
        if (image.isPrimary()) {
            List<ProductImage> remaining = images.list(c, image.getProductId());
            if (!remaining.isEmpty()) images.makePrimary(c, image.getProductId(), remaining.get(0).getId());
        }
        return image.getFilename();
    }
}
