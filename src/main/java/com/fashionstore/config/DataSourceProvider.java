package com.fashionstore.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class DataSourceProvider {
    private DataSourceProvider() {}
    public static HikariDataSource create(AppConfig app) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(app.dbUrl());
        config.setUsername(app.dbUsername());
        config.setPassword(app.dbPassword());
        config.setMaximumPoolSize(app.poolSize());
        config.setMinimumIdle(1);
        config.setConnectionTimeout(10_000);
        config.setValidationTimeout(5_000);
        config.setPoolName("fashion-store");
        return new HikariDataSource(config);
    }
}
