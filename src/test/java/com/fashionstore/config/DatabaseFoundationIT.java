package com.fashionstore.config;

import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Customer;
import com.fashionstore.model.Staff;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.service.AuthService;
import com.fashionstore.util.PasswordUtil;
import com.fashionstore.util.TransactionManager;
import org.postgresql.ds.PGSimpleDataSource;
import org.junit.jupiter.api.*;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Real PostgreSQL integration checks. Never falls back to application DB credentials. */
class DatabaseFoundationIT {
    private static PGSimpleDataSource control;
    private static PGSimpleDataSource isolated;
    private static TransactionManager tx;
    private static long initialAdmin;
    private static final String SCHEMA = "it_fashion_" + UUID.randomUUID().toString().replace("-", "");
    private static boolean schemaCreated;
    private static final String PASSWORD = "synthetic-password-for-IT-only";

    @BeforeAll static void initialize() throws Exception {
        Map<String, String> env = System.getenv();
        assumeTrue("true".equalsIgnoreCase(env.get("RUN_DB_TESTS")),
                "Set RUN_DB_TESTS=true only on a separate test branch/database and role");
        Map<String, String> testEnv = new HashMap<>();
        testEnv.put("APP_ENV", "test");
        testEnv.put("DB_POOL_SIZE", "2");
        for (String key : new String[]{"DB_URL", "DB_USERNAME", "DB_PASSWORD"}) {
            String value = env.get("TEST_" + key);
            if (value == null || value.isBlank()) throw new IllegalStateException("TEST_" + key + " is required");
            testEnv.put(key, value);
        }
        AppConfig app = AppConfig.fromEnvironment(testEnv);
        URI testUri = URI.create(app.dbUrl().substring(5));
        // Deliberately require a clearly named, independently created test DB.
        if (testUri.getHost().toLowerCase(java.util.Locale.ROOT).contains("-pooler."))
            throw new IllegalStateException("Use the direct test endpoint for schema-isolated integration tests");
        if (!testUri.getPath().endsWith("_test")) throw new IllegalStateException("Test database name must end in _test");
        String runtimeUrl = env.get("DB_URL");
        if (runtimeUrl != null && !runtimeUrl.isBlank()) {
            URI runtimeUri = URI.create(runtimeUrl.substring(5));
            if (endpoint(runtimeUri).equals(endpoint(testUri)) && runtimeUri.getPath().equals(testUri.getPath()))
                throw new IllegalStateException("Test and runtime databases must be different");
        }
        if (app.dbUsername().equals(env.get("DB_USERNAME")))
            throw new IllegalStateException("Use a dedicated test database role, not DB_USERNAME");
        control = DataSourceProvider.create(app);
        try (Connection c = control.getConnection(); Statement statement = c.createStatement()) {
            statement.execute("CREATE SCHEMA " + SCHEMA);
            schemaCreated = true;
        }
        isolated = new PGSimpleDataSource() {
            @Override
            public Connection getConnection() throws SQLException {
                Connection c = super.getConnection();
                try {
                    c.setSchema(SCHEMA);

                    if (!SCHEMA.equals(c.getSchema())) {
                        throw new SQLException("Test schema isolation failed");
                    }

                    return c;
                } catch (SQLException | RuntimeException e) {
                    try {
                        c.close();
                    } catch (SQLException closeError) {
                        e.addSuppressed(closeError);
                    }
                    throw e;
                }
            }
        };

        isolated.setUrl(app.dbUrl());
        isolated.setUser(app.dbUsername());
        isolated.setPassword(app.dbPassword());
        isolated.setSslfactory(
                "org.postgresql.ssl.DefaultJavaSSLFactory");
        tx = new TransactionManager(isolated);
        tx.inTransaction(c -> {
            // The test DataSource sets search_path on every connection; fail before any DDL if isolation fails.
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT current_schema()")) {
                assertTrue(rs.next());
                assertEquals(SCHEMA, rs.getString(1));
            }
            return null;
        });
        apply("database/01_schema.sql");
        apply("database/02_user_cart_schema.sql");
        apply("database/migrations/V003__order_user_references.sql");
        apply("database/migrations/V004__catalog_schema.sql");
        apply("database/migrations/V005__catalog_references.sql");
        apply("database/migrations/V006__auth_session_version.sql");
        apply("database/migrations/V007__checkout_schema.sql");
        apply("database/migrations/V008__checkout_references.sql");
        apply("database/migrations/V009__email_outbox.sql");
        apply("database/migrations/V010__vnpay_sandbox.sql");
        apply("database/migrations/V011__inventory_adjustment_requests.sql");
        apply("database/migrations/V012__inventory_adjustment_audit.sql");
        apply("database/migrations/V013__email_payment_event.sql");
        apply("database/migrations/V014__email_cancel_event.sql");
        apply("database/migrations/V015__email_refund_event.sql");
        initialAdmin=new com.fashionstore.service.StaffService(tx).bootstrapFirstAdmin("bootstrap-"+UUID.randomUUID()+"@example.invalid",PASSWORD);
    }

    @Test void checkoutCommitReplayCancel() throws Exception { CheckoutChecks.commitReplayAndCancel(tx,initialAdmin); }
    @Test void checkoutStaleReviewRollback() { CheckoutChecks.staleReviewAndRollback(tx); }
    @Test void checkoutConcurrentLastStock() throws Exception { CheckoutChecks.competingBuyers(tx,true); }
    @Test void checkoutConcurrentLastCouponUse() throws Exception { CheckoutChecks.competingBuyers(tx,false); }
    @Test void onlineSuccess() throws Exception { CheckoutChecks.online(tx,initialAdmin,true); }
    @Test void onlinePaidAfterCancel() throws Exception { CheckoutChecks.paidAfterCancel(tx,initialAdmin); }
    @Test void onlineFailure() throws Exception { CheckoutChecks.online(tx,initialAdmin,false); }
    @Test void customerCancelRules() throws Exception { CheckoutChecks.customerCancel(tx,initialAdmin); }
    @Test void abandonedVnPayReleasesStock() { CheckoutChecks.expiredVnPayReleasesStock(tx); }
    @Test void checkoutCollectCodOnce() { CheckoutChecks.collectCod(tx,initialAdmin); }
    @Test void emailOutboxLifecycleAndRetry() { CheckoutChecks.emailOutboxLifecycleAndRetry(tx,initialAdmin); }
    @RepeatedTest(3)
    void concurrentCancelAndDispatch() throws Exception {
        CheckoutChecks.concurrentCancelAndDispatch(tx, initialAdmin);
    }
    // Nghiệp vụ kho, đơn và vận chuyển của nhân viên.
    @Test void fullLifecycleKeepsStockAndHistory() throws Exception { new StaffOrderChecks(tx, initialAdmin).fullLifecycleKeepsStockAndHistory(); }
    @Test void skippedAndBackwardTransitionsRejected() throws Exception { new StaffOrderChecks(tx, initialAdmin).skippedAndBackwardTransitionsRejected(); }
    @Test void cancelProcessingReleasesEverything() throws Exception { new StaffOrderChecks(tx, initialAdmin).cancelProcessingReleasesEverything(); }
    @Test void cancelAfterDispatchRejected() throws Exception { new StaffOrderChecks(tx, initialAdmin).cancelAfterDispatchRejected(); }
    @Test void createOrderIsAllOrNothing() throws Exception { new StaffOrderChecks(tx, initialAdmin).createOrderIsAllOrNothing(); }
    @Test void createOrderRejectsForeignOrMismatchedLines() throws Exception { new StaffOrderChecks(tx, initialAdmin).createOrderRejectsForeignOrMismatchedLines(); }
    @Test void discountAboveSubtotalRejected() { new StaffOrderChecks(tx, initialAdmin).discountAboveSubtotalRejected(); }
    @Test void shipmentCreationRules() throws Exception { new StaffOrderChecks(tx, initialAdmin).shipmentCreationRules(); }
    @Test void ordersAreSearchedAndPaged() throws Exception { new StaffOrderChecks(tx, initialAdmin).ordersAreSearchedAndPaged(); }
    @Test void shipmentsAreSearchedAndPaged() throws Exception { new StaffOrderChecks(tx, initialAdmin).shipmentsAreSearchedAndPaged(); }
    @Test void codWaitingListEmptiesAfterCollection() throws Exception { new StaffOrderChecks(tx, initialAdmin).codWaitingListEmptiesAfterCollection(); }
    @Test void adjustmentKeepsStaffAndReason() throws Exception { new StaffOrderChecks(tx, initialAdmin).adjustmentKeepsStaffAndReason(); }
    @Test void adminProductSearch() throws Exception { new StaffOrderChecks(tx, initialAdmin).adminProductSearch(); }
    @Test void dashboardFollowsOrder() throws Exception { new StaffOrderChecks(tx, initialAdmin).dashboardFollowsOrder(); }
    @Test void failedDeliveryRetryDeductsOnce() throws Exception { new StaffOrderChecks(tx, initialAdmin).failedDeliveryRetryDeductsOnce(); }
    @Test void concurrentDoubleDispatchDeductsOnce() throws Exception { new StaffOrderChecks(tx, initialAdmin).concurrentDoubleDispatchDeductsOnce(); }
    @Test void dispatchRollsBackWhenSecondSkuFails() throws Exception { new StaffOrderChecks(tx, initialAdmin).dispatchRollsBackWhenSecondSkuFails(); }
    @Test void concurrentAdjustmentsAreNotLost() throws Exception { new StaffOrderChecks(tx, initialAdmin).concurrentAdjustmentsAreNotLost(); }
    @Test void concurrentSameRequestAdjustsOnce() throws Exception { new StaffOrderChecks(tx, initialAdmin).concurrentSameRequestAdjustsOnce(); }
    @Test void adjustmentInputRules() throws Exception { new StaffOrderChecks(tx, initialAdmin).adjustmentInputRules(); }
    private static String endpoint(URI uri) {
        return uri.getHost().toLowerCase(java.util.Locale.ROOT).replaceFirst("-pooler\\.", ".")
                + ":" + (uri.getPort() == -1 ? 5432 : uri.getPort());
    }

    @AfterAll static void cleanup() throws SQLException {
        if (control != null && schemaCreated) {
            try (Connection c = control.getConnection(); Statement statement = c.createStatement()) {
                statement.execute("DROP SCHEMA " + SCHEMA + " CASCADE");
            }
        }
    }

    private static void apply(String file) {
        tx.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                s.execute(Files.readString(Path.of(file)));
            }
            return null;
        });
    }

    @Test void authRegistrationLoginPasswordChangeAndInactive() {
        AuthService auth = new AuthService(tx);
        String email = "customer-" + UUID.randomUUID() + "@example.invalid";
        long id = auth.register(" " + email.toUpperCase(java.util.Locale.ROOT) + " ", PASSWORD, "Test Customer", null);
        var user = auth.login(email, PASSWORD);
        assertInstanceOf(Customer.class, user);
        assertEquals(id, user.getId());
        assertNull(user.getPasswordHash());
        assertThrows(IllegalArgumentException.class, () -> auth.register(email, PASSWORD, "Duplicate", null));
        assertThrows(IllegalArgumentException.class, () -> auth.login(email, "wrong-password"));
        String newPassword = "synthetic-new-password-for-IT";
        auth.changePassword(id, email, PASSWORD, newPassword);
        assertThrows(IllegalArgumentException.class, () -> auth.login(email, PASSWORD));
        assertEquals(id, auth.login(email, newPassword).getId());
        tx.inTransaction(c -> {
            try (PreparedStatement s = c.prepareStatement("UPDATE users SET is_active = false WHERE id = ?")) {
                s.setLong(1, id);
                assertEquals(1, s.executeUpdate());
            }
            return null;
        });
        assertThrows(IllegalArgumentException.class, () -> auth.login(email, newPassword));
    }
    @Test
    void inventoryAdjustmentRetry() {
        CatalogInventoryChecks.inventoryAdjustmentRetry(tx);
    }

    @Test void staffRoleAndMigrationForeignKeys() {
        apply("database/migrations/V003__order_user_references.sql"); // rerun-safe
        String email = "staff-" + UUID.randomUUID() + "@example.invalid";
        long staffId = tx.inTransaction(c -> {
            long id;
            try (PreparedStatement s = c.prepareStatement(
                    "INSERT INTO users(email,password_hash) VALUES (?,?) RETURNING id")) {
                s.setString(1, email); s.setString(2, PasswordUtil.hashPassword(PASSWORD));
                try (ResultSet rs = s.executeQuery()) { assertTrue(rs.next()); id = rs.getLong(1); }
            }
            try (PreparedStatement s = c.prepareStatement("INSERT INTO staff(user_id,role) VALUES (?,'ADMIN')")) {
                s.setLong(1, id); s.executeUpdate();
            }
            return id;
        });
        Staff staff = assertInstanceOf(Staff.class, new AuthService(tx).login(email, PASSWORD));
        assertEquals(staffId, staff.getId());
        assertEquals(StaffRole.ADMIN, staff.getRole());

        // Orders must reference an existing customer, not an arbitrary staff user.
        DataAccessException invalidOrder = assertThrows(DataAccessException.class,
                () -> tx.inTransaction(c -> insertOrder(c, staffId)));
        assertEquals("23503", ((SQLException) invalidOrder.getCause()).getSQLState());

        long customerId = new AuthService(tx).register("buyer-" + UUID.randomUUID() + "@example.invalid",
                PASSWORD, "Buyer", null);
        long orderId = tx.inTransaction(c -> insertOrder(c, customerId));
        DataAccessException invalidActor = assertThrows(DataAccessException.class,
                () -> tx.inTransaction(c -> { insertHistory(c, orderId, customerId); return null; }));
        assertEquals("23503", ((SQLException) invalidActor.getCause()).getSQLState());
        tx.inTransaction(c -> { insertHistory(c, orderId, null); insertHistory(c, orderId, staffId); return null; });
    }

    @Test void realRollbackLeavesNoPartialRows() {
        String email = "rollback-" + UUID.randomUUID() + "@example.invalid";
        assertThrows(IllegalStateException.class, () -> tx.inTransaction(c -> {
            try (PreparedStatement s = c.prepareStatement("INSERT INTO users(email,password_hash) VALUES (?,?)")) {
                s.setString(1, email);
                s.setString(2, "synthetic-not-a-login-hash");
                s.executeUpdate();
            }
            throw new IllegalStateException("force rollback");
        }));
        long count = tx.inTransaction(c -> {
            try (PreparedStatement s = c.prepareStatement("SELECT count(*) FROM users WHERE email = ?")) {
                s.setString(1, email);
                try (ResultSet rs = s.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); }
            }
        });
        assertEquals(0L, count);
    }

    @Test void inventoryDaoKeepsCallerConnectionOpen() {
        tx.inTransaction(c -> {
            var inventory = new com.fashionstore.dao.InventoryDAO().getCentral(c);
            assertNotNull(inventory);
            assertEquals(1L, inventory.getId());
            assertFalse(c.isClosed());
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT 1")) {
                assertTrue(rs.next());
            }
            return null;
        });
    }

    @Test void catalogProductLifecycleAndCart() {
        CatalogInventoryChecks.catalogAndCart(tx);
    }

    @Test void concurrentReservationsAndStockInvariants() throws Exception {
        CatalogInventoryChecks.concurrentReservations(tx);
    }

    @Test void accountPermissionsAndVersionRevocation() {
        AccountChecks.permissions(tx,initialAdmin);
    }

    @Test void profileAddressOwnershipAndConcurrentDefault() throws Exception {
        AccountChecks.addresses(tx);
    }

    private static long insertOrder(Connection c, long customerId) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("""
                INSERT INTO orders(order_number,customer_id,status,subtotal,total,recipient_name,recipient_phone,shipping_address)
                VALUES (?,?,'PENDING',100,100,'Fixture','000','Test address') RETURNING id
                """)) {
            s.setString(1, UUID.randomUUID().toString()); s.setLong(2, customerId);
            try (ResultSet rs = s.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); }
        }
    }

    private static void insertHistory(Connection c, long orderId, Long staffId) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("""
                INSERT INTO order_status_history(order_id,to_status,changed_by_staff_id,reason)
                VALUES (?,'PENDING',?,'test fixture')
                """)) {
            s.setLong(1, orderId);
            if (staffId == null) s.setNull(2, Types.BIGINT); else s.setLong(2, staffId);
            s.executeUpdate();
        }
    }
}
