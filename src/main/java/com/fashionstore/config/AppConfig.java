// Gói config khởi tạo ứng dụng và kết nối cơ sở dữ liệu.
package com.fashionstore.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// Gom URL, tài khoản DB và giới hạn kết nối vào một cấu hình bất biến.
public record AppConfig(String dbUrl, String dbUsername, String dbPassword, int poolSize) {
    // Chỉ chấp nhận những tham số JDBC ứng dụng có xử lý.
    private static final Set<String> OPTIONS = Set.of("sslmode", "channelbinding",
            "connecttimeout", "sockettimeout", "tcpkeepalive");

    // Nhận bản đồ biến môi trường để dùng được cả khi chạy thật và kiểm thử.
    public static AppConfig fromEnvironment(Map<String, String> env) {
        // Khi không chỉ định môi trường, chọn development.
        String mode = env.getOrDefault("APP_ENV", "development").trim();
        // So sánh với bốn chế độ đã hỗ trợ.
        if (!Set.of("development", "production", "test", "local").contains(mode))
            // Dừng khởi động nếu cấu hình sai tên chế độ.
            throw new IllegalStateException("Invalid APP_ENV");
        // Yêu cầu có DB_URL rồi kiểm tra địa chỉ theo môi trường.
        String url = validatedUrl(required(env, "DB_URL"), mode);
        // Đọc giới hạn kết nối tùy chọn.
        String sizeValue = env.get("DB_POOL_SIZE");
        // Biến lưu giới hạn sau khi chuyển thành số nguyên.
        int size;
        // Nếu thiếu hoặc để trống, dùng 5 kết nối tối đa.
        try { size = Integer.parseInt(sizeValue == null || sizeValue.isBlank() ? "5" : sizeValue.trim()); }
        // Báo lỗi cấu hình thay vì dùng ngầm một giá trị không hợp lệ.
        catch (NumberFormatException e) { throw new IllegalStateException("DB_POOL_SIZE must be an integer"); }
        // Chỉ chấp nhận kích thước pool từ 1 tới 20.
        if (size < 1 || size > 20) throw new IllegalStateException("DB_POOL_SIZE must be between 1 and 20");
        // Tên đăng nhập và mật khẩu phải được truyền riêng.
        return new AppConfig(url, required(env, "DB_USERNAME"), required(env, "DB_PASSWORD"), size);
    }

    // Kiểm tra URL PostgreSQL trước khi chuyển cho driver.
    private static String validatedUrl(String value, String mode) {
        // Bỏ khoảng trắng ở hai đầu chuỗi.
        String url = value.trim();
        // URI tách tên máy chủ, cổng, đường dẫn và tham số truy vấn.
        URI uri;
        // Dùng bảng tra cứu để phát hiện tham số lặp lại.
        Map<String, String> options = new HashMap<>();
        try {
            // Chỉ hỗ trợ địa chỉ JDBC của PostgreSQL.
            if (!url.startsWith("jdbc:postgresql://")) throw new IllegalArgumentException();
            // Bỏ tiền tố jdbc: gồm 5 ký tự để lớp URI phân tích phần còn lại.
            uri = URI.create(url.substring(5));
            // Cần máy chủ, không nhận thông tin đăng nhập hoặc fragment trong URL.
            if (uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null
                    // Đường dẫn chỉ được chứa một tên cơ sở dữ liệu hợp lệ theo mẫu này.
                    || uri.getPath() == null || !uri.getPath().matches("/[A-Za-z0-9_-]+")
                    // Cho phép bỏ cổng để dùng mặc định, từ chối cổng 0 hoặc lớn hơn 65535.
                    || uri.getPort() == 0 || uri.getPort() > 65535) throw new IllegalArgumentException();
            // Chỉ phân tích khi có tham số sau dấu hỏi.
            if (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) {
                // Tách theo & và giữ cả mục rỗng để không bỏ sót lỗi cú pháp.
                for (String part : uri.getRawQuery().split("&", -1)) {
                    // Tách tên và giá trị tại dấu bằng đầu tiên.
                    String[] pair = part.split("=", 2);
                    // Thiếu cặp tên và giá trị thì URL sai định dạng.
                    if (pair.length != 2) throw new IllegalArgumentException();
                    // Giải mã UTF-8 rồi chuẩn hóa tên để so sánh độc lập ngôn ngữ máy.
                    String name = URLDecoder.decode(pair[0], StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
                    // Giải mã giá trị nhưng giữ nguyên chữ hoa và chữ thường.
                    String option = URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
                    // Prevent credentials, arbitrary factories, duplicate or overriding TLS options in URLs.
                    // Chỉ lưu tên được phép và chưa từng xuất hiện.
                    if (!OPTIONS.contains(name) || options.putIfAbsent(name, option) != null)
                        // Dừng nếu có tùy chọn lạ hoặc trùng.
                        throw new IllegalArgumentException();
                    // pgJDBC option names are case-sensitive; require canonical spelling.
                    // Khôi phục đúng cách viết tên mà driver PostgreSQL phân biệt hoa thường.
                    String canonical = switch (name) {
                        // Tên tùy chọn liên kết kênh xác thực.
                        case "channelbinding" -> "channelBinding";
                        // Tên tùy chọn giới hạn thời gian mở kết nối.
                        case "connecttimeout" -> "connectTimeout";
                        // Tên tùy chọn giới hạn thời gian chờ đọc qua socket.
                        case "sockettimeout" -> "socketTimeout";
                        // Tên tùy chọn duy trì kết nối TCP.
                        case "tcpkeepalive" -> "tcpKeepAlive";
                        // Giữ nguyên tên đã chuẩn hóa cho tùy chọn còn lại.
                        default -> name;
                    };
                    // Đối chiếu với tên ban đầu để loại cách viết sai.
                    if (!pair[0].equals(canonical)) throw new IllegalArgumentException();
                }
            }
        // Gom lỗi cú pháp URL và lỗi tùy chọn về cùng một thông báo.
        } catch (IllegalArgumentException e) {
            // Không đưa URL người dùng cung cấp vào thông báo lỗi.
            throw new IllegalStateException("DB_URL must be a single-host PostgreSQL JDBC URL with supported options; put credentials in separate environment variables");
        }
        // Nhận biết địa chỉ máy cục bộ ở dạng tên, IPv4 hoặc IPv6.
        boolean loopback = Set.of("localhost", "127.0.0.1", "[::1]", "::1")
                .contains(uri.getHost().toLowerCase(Locale.ROOT));
        // Lấy chế độ TLS mà người vận hành đã chỉ định.
        String tls = options.get("sslmode");
        // Nếu chưa có, bổ sung cấu hình kiểm tra chứng chỉ và tên máy chủ.
        if (tls == null) {
            // Normalize a missing query or trailing question mark.
            // Chọn dấu nối phù hợp tùy URL đã có dấu hỏi hoặc tham số khác chưa.
            return url + (url.endsWith("?") ? "" : uri.getRawQuery() == null ? "?" : "&") + "sslmode=verify-full";
        }
        // Mặc định yêu cầu verify-full.
        if (!"verify-full".equals(tls)
                // Chỉ cho tắt TLS với máy cục bộ trong chế độ local hoặc test.
                && !("disable".equals(tls) && loopback && ("local".equals(mode) || "test".equals(mode)))) {
            // Dừng khởi động khi cấu hình nằm ngoài các trường hợp trên.
            throw new IllegalStateException("DB_URL requires sslmode=verify-full (disable only for explicit local/test loopback)");
        }
        // Trả URL đã kiểm tra.
        return url;
    }

    // Đọc một biến cấu hình bắt buộc theo tên.
    private static String required(Map<String, String> env, String key) {
        // Lấy giá trị từ môi trường được truyền vào.
        String value = env.get(key);
        // Chỉ nêu tên biến còn thiếu, không in nội dung bí mật.
        if (value == null || value.isBlank()) throw new IllegalStateException(key + " is required");
        // Giữ nguyên giá trị gốc, kể cả khoảng trắng trong mật khẩu.
        return value;
    }

    // Ghi đè cách hiển thị mặc định của record.
    @Override public String toString() {
        // Ẩn URL và thông tin tài khoản nếu cấu hình xuất hiện trong log.
        return "AppConfig[dbUrl=<redacted>, dbUsername=<redacted>, dbPassword=<redacted>, poolSize=" + poolSize + "]";
    }
}
