package com.fashionstore.dto;
import com.fashionstore.model.ProductVariant;

public record VariantStock(ProductVariant variant,int available) {
    public ProductVariant getVariant(){return variant;}
    public int getAvailable(){return available;}
}
