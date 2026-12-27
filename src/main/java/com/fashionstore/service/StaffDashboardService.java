package com.fashionstore.service;

import com.fashionstore.dao.StaffDashboardDAO;
import com.fashionstore.util.TransactionManager;

public final class StaffDashboardService {
    private final StaffDashboardDAO dao = new StaffDashboardDAO();
    private final TransactionManager transactions;

    public StaffDashboardService(TransactionManager transactions) { this.transactions = transactions; }

    public StaffDashboardDAO.Summary summary() { return transactions.inTransaction(dao::summary); }
}
