package com.fashionstore.config;

import java.sql.*;

public final class CatalogDatabase {
    private CatalogDatabase() {}

    public interface Work<T> {
        T run(Connection c) throws SQLException;
    }

    public static <T> T transaction(Work<T> work) throws SQLException {
        String url = System.getenv("DB_URL");
        if (url == null || url.isBlank()) throw new SQLException("Missing DB_URL");
        return transaction(DriverManager.getConnection(url,
                System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD")), work);
    }

    /** Takes ownership of a newly opened connection and closes it on return. */
    public static <T> T transaction(Connection connection, Work<T> work) throws SQLException {
        try (Connection c = connection) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                try {
                    c.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
                throw ex;
            }
        }
    }
}
