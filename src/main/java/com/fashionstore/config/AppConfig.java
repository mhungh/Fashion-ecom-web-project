package com.fashionstore.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record AppConfig(String dbUrl, String dbUsername, String dbPassword, int poolSize) {
    private static final Set<String> OPTIONS = Set.of("sslmode", "channelbinding",
            "connecttimeout", "sockettimeout", "tcpkeepalive");

    public static AppConfig fromEnvironment(Map<String, String> env) {
        String mode = env.getOrDefault("APP_ENV", "development").trim();
        if (!Set.of("development", "production", "test", "local").contains(mode))
            throw new IllegalStateException("Invalid APP_ENV");
        String url = validatedUrl(required(env, "DB_URL"), mode);
        String sizeValue = env.get("DB_POOL_SIZE");
        int size;
        try { size = Integer.parseInt(sizeValue == null || sizeValue.isBlank() ? "5" : sizeValue.trim()); }
        catch (NumberFormatException e) { throw new IllegalStateException("DB_POOL_SIZE must be an integer"); }
        if (size < 1 || size > 20) throw new IllegalStateException("DB_POOL_SIZE must be between 1 and 20");
        return new AppConfig(url, required(env, "DB_USERNAME"), required(env, "DB_PASSWORD"), size);
    }

    private static String validatedUrl(String value, String mode) {
        String url = value.trim();
        URI uri;
        Map<String, String> options = new HashMap<>();
        try {
            if (!url.startsWith("jdbc:postgresql://")) throw new IllegalArgumentException();
            uri = URI.create(url.substring(5));
            if (uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null
                    || uri.getPath() == null || !uri.getPath().matches("/[A-Za-z0-9_-]+")
                    || uri.getPort() == 0 || uri.getPort() > 65535) throw new IllegalArgumentException();
            if (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) {
                for (String part : uri.getRawQuery().split("&", -1)) {
                    String[] pair = part.split("=", 2);
                    if (pair.length != 2) throw new IllegalArgumentException();
                    String name = URLDecoder.decode(pair[0], StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
                    String option = URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
                    // Prevent credentials, arbitrary factories, duplicate or overriding TLS options in URLs.
                    if (!OPTIONS.contains(name) || options.putIfAbsent(name, option) != null)
                        throw new IllegalArgumentException();
                    // pgJDBC option names are case-sensitive; require canonical spelling.
                    String canonical = switch (name) {
                        case "channelbinding" -> "channelBinding";
                        case "connecttimeout" -> "connectTimeout";
                        case "sockettimeout" -> "socketTimeout";
                        case "tcpkeepalive" -> "tcpKeepAlive";
                        default -> name;
                    };
                    if (!pair[0].equals(canonical)) throw new IllegalArgumentException();
                }
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("DB_URL must be a single-host PostgreSQL JDBC URL with supported options; put credentials in separate environment variables");
        }
        boolean loopback = Set.of("localhost", "127.0.0.1", "[::1]", "::1")
                .contains(uri.getHost().toLowerCase(Locale.ROOT));
        String tls = options.get("sslmode");
        if (tls == null) {
            // Normalize a missing query or trailing question mark.
            return url + (url.endsWith("?") ? "" : uri.getRawQuery() == null ? "?" : "&") + "sslmode=verify-full";
        }
        if (!"verify-full".equals(tls)
                && !("disable".equals(tls) && loopback && ("local".equals(mode) || "test".equals(mode)))) {
            throw new IllegalStateException("DB_URL requires sslmode=verify-full (disable only for explicit local/test loopback)");
        }
        return url;
    }

    private static String required(Map<String, String> env, String key) {
        String value = env.get(key);
        if (value == null || value.isBlank()) throw new IllegalStateException(key + " is required");
        return value;
    }

    @Override public String toString() {
        return "AppConfig[dbUrl=<redacted>, dbUsername=<redacted>, dbPassword=<redacted>, poolSize=" + poolSize + "]";
    }
}
