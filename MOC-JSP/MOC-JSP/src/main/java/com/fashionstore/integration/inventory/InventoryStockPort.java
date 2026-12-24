package com.fashionstore.integration.inventory;

import java.sql.Connection;
import java.sql.SQLException;

/** Catalog owns the transaction. Implementations must use the supplied connection. */
public interface InventoryStockPort {
    void create(Connection c, long variantId, String sku) throws SQLException;
    void rename(Connection c, long variantId, String sku) throws SQLException;
    void removeEmpty(Connection c, long variantId) throws SQLException;
}
