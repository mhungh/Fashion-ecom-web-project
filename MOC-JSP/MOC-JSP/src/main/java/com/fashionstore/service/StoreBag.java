package com.fashionstore.service;

import com.fashionstore.dto.BagLine;
import com.fashionstore.dto.StoreProduct;
import java.io.Serializable;
import java.util.*;

public class StoreBag implements Serializable {
    private static final long serialVersionUID = 1L;
    // Session chỉ giữ ID biến thể và số lượng. Giá và tồn lấy lại từ Catalog.
    private final Map<Long, Integer> quantities = new LinkedHashMap<>();
    private final String token = UUID.randomUUID().toString();

    public String getToken() { return token; }

    public synchronized void change(Collection<StoreProduct> products, long id, String action) {
        int old = quantities.getOrDefault(id, 0);
        if ("remove".equals(action)) {
            quantities.remove(id);
            return;
        }
        if ("less".equals(action) && old > 1) {
            quantities.put(id, old - 1);
            return;
        }
        if (!"add".equals(action)) throw new IllegalArgumentException("Thao tác không hợp lệ.");
        for (StoreProduct product : products) {
            for (StoreProduct.Colour color : product.getColours()) {
                for (StoreProduct.Variant variant : color.getVariants()) {
                    if (variant.getId() != id) continue;
                    if (old >= variant.getAvailable()) throw new IllegalArgumentException("Số lượng vượt quá tồn kho.");
                    quantities.put(id, old + 1);
                    return;
                }
            }
        }
        throw new IllegalArgumentException("Biến thể không còn được bán.");
    }

    public synchronized List<BagLine> lines(Collection<StoreProduct> products) {
        List<BagLine> lines = new ArrayList<>();
        for (StoreProduct p : products) {
            for (StoreProduct.Colour color : p.getColours()) {
                for (StoreProduct.Variant v : color.getVariants()) {
                    Integer qty = quantities.get(v.getId());
                    if (qty != null) lines.add(new BagLine(p, v, color.getFront(), qty));
                }
            }
        }
        return lines;
    }
}
