// Gói util cung cấp tiện ích dùng chung.
package com.fashionstore.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.text.Collator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

// Danh mục tỉnh/thành và phường/xã (2 cấp, từ 01/07/2025). Đọc từ assets/data/vn-units.json.
public final class VietnamUnits {
    // Khóa là tên tỉnh, giá trị là các phường/xã của tỉnh đó, xếp theo tiếng Việt.
    private final Map<String, List<String>> wards;

    public VietnamUnits(InputStream json) throws IOException {
        if (json == null) throw new IOException("Thiếu file vn-units.json");
        Map<String, List<String>> raw = new ObjectMapper().readValue(json, new TypeReference<>() {});
        Collator vietnamese = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
        Map<String, List<String>> sorted = new TreeMap<>(vietnamese);
        raw.forEach((province, list) -> sorted.put(province, list.stream().sorted(vietnamese).toList()));
        wards = java.util.Collections.unmodifiableMap(sorted);
    }

    // Tên các tỉnh để dựng dropdown.
    public List<String> provinces() { return List.copyOf(wards.keySet()); }

    // Phường/xã của một tỉnh, tỉnh lạ thì trả danh sách rỗng.
    public List<String> wards(String province) {
        return province == null ? List.of() : wards.entrySet().stream()
                .filter(e -> e.getKey().equals(province)).findFirst().map(Map.Entry::getValue).orElse(List.of());
    }

    // Máy chủ kiểm tra lại: phường phải thuộc đúng tỉnh, không tin dữ liệu từ form.
    public boolean contains(String province, String ward) {
        return ward != null && wards(province).contains(ward);
    }
}
