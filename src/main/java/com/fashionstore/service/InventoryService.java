package com.fashionstore.service;

import com.fashionstore.dao.InventoryItemDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.InventoryItem;
import com.fashionstore.util.TransactionManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class InventoryService {
    private final InventoryItemDAO dao;
    private final TransactionManager transactions;
    public InventoryService(InventoryItemDAO dao, TransactionManager transactions) {
        this.dao = dao; this.transactions = transactions;
    }

    public List<InventoryItem> list() {
        return transactions.inTransaction(c -> dao.findAll(c));
    }

    public InventoryItem adjust(long variantId, int delta) {
        requireId(variantId);
        if (delta == 0) throw new ValidationException("delta must not be zero");
        return transactions.inTransaction(c -> {
            if (!dao.adjustOnHand(c, variantId, delta))
                throw new ConflictException("Inventory adjustment conflicts with reserved stock or missing SKU");
            return dao.findByVariant(c, variantId);
        });
    }

    /** Transaction-participating checkout/order contract. Caller controls commit. */
    public void reserve(Connection c, long variantId, int quantity) {
        mutate(c, variantId, quantity, Mutation.RESERVE);
    }
    public void release(Connection c, long variantId, int quantity) {
        mutate(c, variantId, quantity, Mutation.RELEASE);
    }
    public void deduct(Connection c, long variantId, int quantity) {
        mutate(c, variantId, quantity, Mutation.DEDUCT);
    }

    private void mutate(Connection c, long variantId, int quantity, Mutation operation) {
        requireId(variantId);
        if (quantity <= 0) throw new ValidationException("quantity must be positive");
        try {
            if (c.getAutoCommit()) throw new IllegalStateException("Inventory mutation requires a caller-managed transaction");
            boolean changed = switch (operation) {
                case RESERVE -> dao.reserve(c, variantId, quantity);
                case RELEASE -> dao.release(c, variantId, quantity);
                case DEDUCT -> dao.deduct(c, variantId, quantity);
            };
            if (!changed) throw new ConflictException("Stock changed or quantity is unavailable");
        } catch (SQLException e) {
            throw new DataAccessException("Inventory operation failed", e);
        }
    }
    private void requireId(long id) { if (id <= 0) throw new ValidationException("variantId must be positive"); }
    private enum Mutation { RESERVE, RELEASE, DEDUCT }
}
