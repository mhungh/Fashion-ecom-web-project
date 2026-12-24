package com.fashionstore.dto;

import com.fashionstore.model.*;
import java.util.List;

public class ProductDetailView {
    private final Product product;
    private final List<ProductVariant> variants;
    private final List<ProductImage> images;

    public ProductDetailView(Product product, List<ProductVariant> variants, List<ProductImage> images) {
        this.product = product;
        this.variants = variants;
        this.images = images;
    }

    public Product getProduct() { return product; }
    public List<ProductVariant> getVariants() { return variants; }
    public List<ProductImage> getImages() { return images; }
}
