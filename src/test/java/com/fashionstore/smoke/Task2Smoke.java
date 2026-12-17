package com.fashionstore.smoke;

import com.fashionstore.config.AppConfig;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.util.PasswordUtil;
import com.fashionstore.util.TransactionManager;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

/** Dependency-free checks, also called by JUnit; runnable without Maven or Neon credentials. */
public final class Task2Smoke {
    public static void main(String[] args) {
        configuration();
        transaction();
        passwords();
        System.out.println("PASS: configuration, transaction (commit/rollback/abort), password hashing");
    }

    public static void configuration() {
        Map<String, String> env = new HashMap<>(Map.of(
                "DB_URL", "jdbc:postgresql://example.neon.tech/neondb",
                "DB_USERNAME", "test_role", "DB_PASSWORD", "synthetic-secret"));
        check(AppConfig.fromEnvironment(env).dbUrl().endsWith("?sslmode=verify-full"), "default TLS");
        env.put("DB_POOL_SIZE", "");
        check(AppConfig.fromEnvironment(env).poolSize() == 5, "blank pool defaults");
        check(!AppConfig.fromEnvironment(env).toString().contains("synthetic-secret"), "redacted password");
        check(!AppConfig.fromEnvironment(env).toString().contains("example.neon.tech"), "redacted endpoint");
        env.put("DB_POOL_SIZE", "21");
        expect(IllegalStateException.class, () -> AppConfig.fromEnvironment(env));
        env.put("DB_POOL_SIZE", "2");
        for (String query : List.of("sslmode=disable", "sslmode=require",
                "sslmode=verify-full&sslmode=disable", "sslmode=verify-full&sslfactory=bad",
                "user=bad", "password=secret", "sslmode=verify-full&%73slmode=disable")) {
            env.put("DB_URL", "jdbc:postgresql://example.neon.tech/test?" + query);
            expect(IllegalStateException.class, () -> AppConfig.fromEnvironment(env));
        }
        env.put("DB_URL", "jdbc:postgresql://example.neon.tech/test?sslmode=verify-full&channelBinding=require");
        check(AppConfig.fromEnvironment(env).poolSize() == 2, "Neon TLS configuration");
        env.put("DB_URL", "jdbc:postgresql://localhost:5432/fashion_test?sslmode=disable");
        expect(IllegalStateException.class, () -> AppConfig.fromEnvironment(env));
        env.put("APP_ENV", "local");
        check(AppConfig.fromEnvironment(env).dbUrl().contains("sslmode=disable"), "explicit loopback only");
        env.put("DB_URL", "jdbc:postgresql://example.neon.tech/test?sslmode=disable");
        expect(IllegalStateException.class, () -> AppConfig.fromEnvironment(env));
        env.remove("DB_PASSWORD");
        expect(IllegalStateException.class, () -> AppConfig.fromEnvironment(env));
    }

    public static void transaction() {
        Fake success = new Fake(false, false);
        check(success.manager().inTransaction(c -> 7) == 7, "return value");
        check(success.events.equals(List.of("getConnection", "setAutoCommit:false", "commit", "close")), "successful transaction");

        Fake runtime = new Fake(false, false);
        IllegalArgumentException original = new IllegalArgumentException("work");
        check(expect(IllegalArgumentException.class, () -> runtime.manager().inTransaction(c -> {throw original;})) == original, "preserve runtime");
        check(runtime.events.equals(List.of("getConnection", "setAutoCommit:false", "rollback", "close")), "rollback runtime");
        Fake checked = new Fake(false, false);
        DataAccessException wrapped = expect(DataAccessException.class, () -> checked.manager().inTransaction(c -> {throw new SQLException("work");}));
        check(wrapped.getCause() instanceof SQLException && checked.events.contains("rollback"), "checked rollback");
        Fake error = new Fake(false, false);
        expect(AssertionError.class, () -> error.manager().inTransaction(c -> {throw new AssertionError("work");}));
        check(error.events.contains("rollback") && !error.events.contains("commit"), "rollback Error");
        Fake rollbackFailed = new Fake(true, false);
        Throwable failed = expect(IllegalArgumentException.class, () -> rollbackFailed.manager().inTransaction(c -> {throw new IllegalArgumentException("work");}));
        check(failed.getSuppressed().length == 1, "rollback failure retained");
        check(rollbackFailed.events.equals(List.of("getConnection", "setAutoCommit:false", "rollback", "abort", "close")), "never commit or turn on autocommit");
        Fake commitFailed = new Fake(false, true);
        expect(DataAccessException.class, () -> commitFailed.manager().inTransaction(c -> 1));
        check(commitFailed.events.equals(List.of("getConnection", "setAutoCommit:false", "commit", "rollback", "close")), "commit exception rollback");
    }

    public static void passwords() {
        String password = "synthetic-password-only-for-test";
        String a = PasswordUtil.hashPassword(password);
        String b = PasswordUtil.hashPassword(password);
        check(!a.equals(b), "distinct salts");
        check(PasswordUtil.verifyPassword(password, a), "correct password");
        check(!PasswordUtil.verifyPassword("incorrect-password", a), "wrong password");
        check(!PasswordUtil.verifyPassword(password, "malformed:hash"), "malformed hash");
        check(!PasswordUtil.verifyPassword(null, a), "null rejected");
    }

    private static final class Fake {
        final List<String> events = new ArrayList<>();
        final boolean rollbackFails, commitFails;
        Fake(boolean rollbackFails, boolean commitFails) {
            this.rollbackFails = rollbackFails; this.commitFails = commitFails;
        }
        TransactionManager manager() {
            Connection connection = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                        String name = method.getName();
                        events.add(name.equals("setAutoCommit") ? name + ":" + args[0] : name);
                        if ((name.equals("rollback") && rollbackFails) || (name.equals("commit") && commitFails))
                            throw new SQLException("synthetic JDBC failure");
                        return null;
                    });
            DataSource source = (DataSource) Proxy.newProxyInstance(DataSource.class.getClassLoader(),
                    new Class<?>[]{DataSource.class}, (proxy, method, args) -> {
                        if (!method.getName().equals("getConnection")) throw new UnsupportedOperationException();
                        events.add("getConnection");
                        return connection;
                    });
            return new TransactionManager(source);
        }
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static <T extends Throwable> T expect(Class<T> type, Runnable action) {
        try { action.run(); }
        catch (Throwable thrown) {
            if (type.isInstance(thrown)) return type.cast(thrown);
            throw new AssertionError("Expected " + type + ", got " + thrown.getClass(), thrown);
        }
        throw new AssertionError("Expected " + type);
    }
}
