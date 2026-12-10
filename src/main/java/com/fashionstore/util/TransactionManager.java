package com.fashionstore.util;

import com.fashionstore.exception.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

public final class TransactionManager {
    @FunctionalInterface public interface Work<T> { T run(Connection connection) throws Exception; }
    private final DataSource dataSource;
    public TransactionManager(DataSource dataSource) { this.dataSource = dataSource; }

    public <T> T inTransaction(Work<T> work) {
        try (Connection connection = dataSource.getConnection()) {
            boolean previous = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (Exception e) {
                try { connection.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                if (e instanceof RuntimeException runtime) throw runtime;
                throw new DataAccessException("Transaction failed", e);
            } finally {
                try { connection.setAutoCommit(previous); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not acquire database connection", e);
        }
    }
}
