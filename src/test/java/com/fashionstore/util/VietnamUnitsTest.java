package com.fashionstore.util;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VietnamUnitsTest {
    @Test void dataIsCompleteAndWardMustBelongToProvince() throws Exception {
        try (var in = Files.newInputStream(Path.of("src/main/webapp/assets/data/vn-units.json"))) {
            var units = new VietnamUnits(in);
            assertEquals(34, units.provinces().size());
            assertEquals(3321, units.provinces().stream().mapToInt(p -> units.wards(p).size()).sum());
            assertTrue(units.contains("Thành phố Hà Nội", "Phường Ba Đình"));
            assertFalse(units.contains("Thành phố Hồ Chí Minh", "Phường Ba Đình"));
            assertFalse(units.contains(null, null));
        }
    }
}
