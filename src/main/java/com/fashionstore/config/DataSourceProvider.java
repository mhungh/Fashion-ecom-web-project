package com.fashionstore.config;

import org.postgresql.ds.PGSimpleDataSource;

/** Nguồn JDBC không tạo pool, dành riêng cho CLI và kiểm thử không có JNDI. */
public final class DataSourceProvider {

    private DataSourceProvider() {}

    public static PGSimpleDataSource create(AppConfig app) {
        var source = new PGSimpleDataSource();
        source.setUrl(app.dbUrl());
        source.setUser(app.dbUsername());
        source.setPassword(app.dbPassword());
        source.setSslfactory("org.postgresql.ssl.DefaultJavaSSLFactory");
        return source;
    }
}