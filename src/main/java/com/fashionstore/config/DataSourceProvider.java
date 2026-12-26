package com.fashionstore.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class DataSourceProvider {

    private DataSourceProvider() {}

    public static HikariDataSource create(AppConfig app) {
        return new HikariDataSource(configuration(app));
    }

    static HikariConfig configuration(AppConfig app) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName("org.postgresql.Driver");
        config.setJdbcUrl(app.dbUrl());
        config.setUsername(app.dbUsername());
        config.setPassword(app.dbPassword());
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