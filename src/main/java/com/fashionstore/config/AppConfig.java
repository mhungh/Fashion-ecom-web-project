package com.fashionstore.config;

import java.util.Map;

public record AppConfig(String dbUrl, String dbUsername, String dbPassword, int poolSize) {
    public static AppConfig fromEnvironment(Map<String, String> env) {
        String url = required(env, "DB_URL");
        if (!url.startsWith("jdbc:postgresql:")) throw new IllegalStateException("DB_URL must be PostgreSQL JDBC");
        int size;
        try { size = Integer.parseInt(env.getOrDefault("DB_POOL_SIZE", "5")); }
        catch (NumberFormatException e) { throw new IllegalStateException("DB_POOL_SIZE must be an integer", e); }
        if (size < 1 || size > 20) throw new IllegalStateException("DB_POOL_SIZE must be between 1 and 20");
        return new AppConfig(url, required(env, "DB_USERNAME"), required(env, "DB_PASSWORD"), size);
    }

    private static String required(Map<String, String> env, String key) {
        String value = env.get(key);
        if (value == null || value.isBlank()) throw new IllegalStateException(key + " is required");
        return value;
    }
}
