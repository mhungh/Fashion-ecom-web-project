package com.fashionstore.service;

import com.fashionstore.dto.StoreProduct;
import com.fashionstore.dto.StoreProduct.Colour;
import com.fashionstore.dto.StoreProduct.Variant;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;

public class StoreService {
    private static final BigDecimal LOW = new BigDecimal("1000000");
    private static final BigDecimal HIGH = new BigDecimal("1500000");

    public List<StoreProduct> best(Collection<StoreProduct> products) {
        List<StoreProduct> result = new ArrayList<>();
        for (StoreProduct p : products) if (p.getSold() > 0) result.add(p);
        result.sort(Comparator.comparingLong(StoreProduct::getSold).reversed());
        return result;
    }

    public List<StoreProduct> group(Collection<StoreProduct> products, String section) {
        List<StoreProduct> group = new ArrayList<>();
        for (StoreProduct p : products) {
            if (section.equals("women") && !"Nữ".equals(p.getAudience())) continue;
            if (section.equals("men") && !"Nam".equals(p.getAudience())) continue;
            if (section.equals("mute") && !"Mute".equals(p.getCollectionName())) continue;
            if (section.equals("bridal") && !"Bridal".equals(p.getCollectionName())) continue;
            group.add(p);
        }
        return group;
    }

    private String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replace('đ', 'd');
    }

    private boolean inRange(BigDecimal price, String range) {
        switch (range) {
            case "low": return price.compareTo(LOW) < 0;
            case "mid": return price.compareTo(LOW) >= 0 && price.compareTo(HIGH) <= 0;
            case "high": return price.compareTo(HIGH) > 0;
            default: return true;
        }
    }

    // Màu, cỡ, giá phải khớp cùng một SKU. Không ghép cỡ của màu này với giá màu khác.
    public List<StoreProduct> filter(List<StoreProduct> group, Map<String,String> filters) {
        String query = normalize(filters.get("q"));
        String category = filters.get("kind");
        String color = filters.get("color");
        String size = filters.get("size");
        List<StoreProduct> results = new ArrayList<>();
        for (StoreProduct p : group) {
            if (!category.isEmpty() && !p.getCategory().equals(category)) continue;
            boolean match = normalize(p.getName()).contains(query) || normalize(p.getCategory()).contains(query)
                    || normalize(p.getCollectionName()).contains(query);
            BigDecimal min = null;
            Colour preview = null;
            for (Colour option : p.getColours()) {
                if (!color.isEmpty() && !color.equals(option.getName())) continue;
                for (Variant v : option.getVariants()) {
                    if (!match && !normalize(v.getColor()).contains(query) && !normalize(v.getSku()).contains(query)) continue;
                    if (!size.isEmpty() && !size.equals(v.getSize())) continue;
                    if (!inRange(v.getPrice(), filters.get("price"))) continue;
                    if (min == null || v.getPrice().compareTo(min) < 0 ||
                            (v.getPrice().compareTo(min) == 0 && option == p.getPreview())) {
                        min = v.getPrice();
                        preview = option;
                    }
                }
            }
            if (min != null) {
                p.setPreview(preview);
                p.setPrice(min);
                results.add(p);
            }
        }
        switch (filters.get("sort")) {
            case "price-asc": results.sort(Comparator.comparing(StoreProduct::getPrice)); break;
            case "price-desc": results.sort(Comparator.comparing(StoreProduct::getPrice).reversed()); break;
            case "name-asc": results.sort(Comparator.comparing(p -> normalize(p.getName()))); break;
        }
        return results;
    }
}
