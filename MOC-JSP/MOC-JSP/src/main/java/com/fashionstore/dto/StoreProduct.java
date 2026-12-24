package com.fashionstore.dto;

import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class StoreProduct extends Product {
    private String code, category, audience, collectionName;
    private long sold;
    private final List<Colour> colours = new ArrayList<>();
    private Colour preview;
    private BigDecimal price;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getAudience() { return audience; }
    public void setAudience(String audience) { this.audience = audience; }
    public String getCollectionName() { return collectionName; }
    public void setCollectionName(String value) { collectionName = value; }
    public long getSold() { return sold; }
    public void setSold(long sold) { this.sold = sold; }
    public List<Colour> getColours() { return colours; }
    public Colour getPreview() { return preview; }
    public void setPreview(Colour preview) { this.preview = preview; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Colour colour(String name) {
        for (Colour colour : colours) {
            if (colour.name.equals(name)) return colour;
        }
        Colour added = new Colour(name);
        colours.add(added);
        return added;
    }

    public static class Colour {
        private final String name;
        private final List<Long> images = new ArrayList<>();
        private final List<Variant> variants = new ArrayList<>();
        private long closeup;
        private boolean zoom;

        public Colour(String name) { this.name = name; }
        public String getName() { return name; }
        public List<Long> getImages() { return images; }
        public List<Variant> getVariants() { return variants; }
        public long getFront() { return images.isEmpty() ? 0 : images.get(0); }
        public long getCloseup() {
            if (closeup > 0) return closeup;
            return images.size() > 1 ? images.get(1) : getFront();
        }
        public void setCloseup(long id) { closeup = id; }
        public boolean isZoom() { return zoom || closeup == 0; }
        public void setZoom(boolean zoom) { this.zoom = zoom; }
        public String getHex() {
            switch (name) {
                case "Đen": return "#191919";
                case "Nâu đậm": return "#453333";
                case "Nâu": return "#815646";
                case "Kem": return "#efe4d0";
                case "Baby Blue": return "#a6bedc";
                case "Ngà": return "#ede7cd";
                case "Trắng": return "#fafafa";
                default: return "#bdbdbd";
            }
        }
    }

    public static class Variant extends ProductVariant {
        private int available;
        public int getAvailable() { return available; }
        public void setAvailable(int available) { this.available = available; }
    }
}
