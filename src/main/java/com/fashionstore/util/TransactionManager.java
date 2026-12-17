package com.fashionstore.util;

import com.fashionstore.exception.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import javax.sql.DataSource;

/** One transaction/connection per service use case. DAOs must not commit or close this connection. */
public final class TransactionManager {
    @FunctionalInterface public interface Work<T> { T run(Connection connection) throws Exception; }
    private final DataSource dataSource;
    public TransactionManager(DataSource dataSource) { this.dataSource = Objects.requireNonNull(dataSource); }

    public <T> T inTransaction(Work<T> work) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (Throwable failure) {
                try {
                    connection.rollback();
                } catch (SQLException | RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                    // Never reset autocommit after a failed rollback: doing so can commit pending writes.
                    // Best-effort discard an unusable physical connection; then close the pool proxy.
                    try { connection.abort(Runnable::run); }
                    catch (SQLException | RuntimeException abortFailure) { failure.addSuppressed(abortFailure); }
                }
                if (failure instanceof RuntimeException runtime) throw runtime;
                if (failure instanceof Error error) throw error;
                throw new DataAccessException("Transaction failed; do not retry a potentially committed write blindly", failure);
            }
            // On success or rollback the transaction is resolved. Hikari restores state on close.
        } catch (SQLException e) {
            throw new DataAccessException("Database connection or transaction cleanup failed", e);
        }
    }
}
