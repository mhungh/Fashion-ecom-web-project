package com.fashionstore.util;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/** Singleton theo mẫu Murach. Tomcat quản lý các kết nối vật lý. */
public final class ConnectionPool {
    private static ConnectionPool pool;
    private final DataSource dataSource;

    private ConnectionPool() {
        try {
            // Tên phải khớp với Resource trong META-INF/context.xml.
            dataSource = InitialContext.doLookup("java:comp/env/jdbc/fashionstore");
        } catch (NamingException e) {
            throw new IllegalStateException("Cannot look up jdbc/fashionstore", e);
        }
    }

    // Chỉ công cụ dòng lệnh và kiểm thử ngoài Tomcat cần truyền nguồn riêng.
    ConnectionPool(DataSource source) {
        dataSource = Objects.requireNonNull(source);
    }

    public static synchronized ConnectionPool getInstance() {
        if (pool == null) pool = new ConnectionPool();
        return pool;
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}
