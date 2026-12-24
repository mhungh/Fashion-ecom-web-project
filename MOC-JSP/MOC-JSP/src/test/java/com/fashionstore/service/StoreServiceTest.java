package com.fashionstore.service;

import com.fashionstore.dto.StoreProduct;
import com.fashionstore.dto.StoreProduct.Variant;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StoreServiceTest {
    private final StoreProduct product = new StoreProduct();

    private void add(long id, String color, String size, int stock, String price) {
        Variant v = new Variant();
        v.setId(id);
        v.setColor(color);
        v.setSize(size);
        v.setPrice(new BigDecimal(price));
        v.setAvailable(stock);
        product.colour(color).getVariants().add(v);
    }

    @Test
    void filtersMatchOneVariant() {
        add(11, "Kem", "S", 2, "790000.00");
        add(12, "Baby Blue", "M", 1, "1790000.00");
        StoreService service = new StoreService();
        Map<String,String> filters = Map.of("color","Baby Blue", "size","S", "price","low",
                "sort","", "kind","", "q","");
        assertTrue(service.filter(List.of(product), filters).isEmpty());
        add(13, "Baby Blue", "S", 2, "850000.00");
        StoreProduct result = service.filter(List.of(product), filters).get(0);
        assertEquals("Baby Blue", result.getPreview().getName());
        assertEquals(new BigDecimal("850000.00"), result.getPrice());
    }

    @Test
    void cartUsesCurrentPriceAndAvailableStock() {
        add(11, "Kem", "S", 0, "790000.00");
        add(12, "Baby Blue", "M", 1, "1790000.00");
        StoreBag bag = new StoreBag();
        List<StoreProduct> products = List.of(product);
        assertThrows(IllegalArgumentException.class, () -> bag.change(products, 11, "add"));
        bag.change(products, 12, "add");
        assertThrows(IllegalArgumentException.class, () -> bag.change(products, 12, "add"));
        product.colour("Baby Blue").getVariants().get(0).setPrice(new BigDecimal("1600000.00"));
        assertEquals(new BigDecimal("1600000.00"), bag.lines(products).get(0).getSubtotal());
        bag.change(products, 12, "remove");
        assertTrue(bag.lines(products).isEmpty());
    }
}
