package com.fashionstore.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class DataSourceProvider {
    private DataSourceProvider() {}

    public static HikariDataSource create(AppConfig app) {
        return new HikariDataSource(configuration(app));
    }

    // Package visibility enables integration tests to use identical settings with a disposable schema.
    static HikariConfig configuration(AppConfig app) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(app.dbUrl());
        config.setUsername(app.dbUsername());
        config.setPassword(app.dbPassword());
        // Use the JDK truststore for public-CA Neon certificates; no unverified socket factory.
        config.addDataSourceProperty("sslfactory", "org.postgresql.ssl.DefaultJavaSSLFactory");
        config.setMaximumPoolSize(app.poolSize());
        config.setMinimumIdle(0);
        config.setConnectionTimeout(10_000);
        config.setValidationTimeout(5_000);
        config.setInitializationFailTimeout(10_000);
        config.setPoolName("fashion-store");
        return config;
    }
}
