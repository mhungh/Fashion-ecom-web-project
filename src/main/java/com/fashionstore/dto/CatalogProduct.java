package com.fashionstore.dto;
import java.math.BigDecimal;

public record CatalogProduct(long id,String name,String categoryName,BigDecimal price,String imageUrl) {
    public long getId(){return id;}
    public String getName(){return name;}
    public String getCategoryName(){return categoryName;}
    public BigDecimal getPrice(){return price;}
    public String getImageUrl(){return imageUrl;}
}
