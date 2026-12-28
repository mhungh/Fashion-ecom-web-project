package com.fashionstore.service;

import com.fashionstore.dao.SalesReportDAO;
import com.fashionstore.dao.StaffDashboardDAO;
import com.fashionstore.util.TransactionManager;
import java.util.List;

public final class StaffDashboardService {
    private final StaffDashboardDAO dao = new StaffDashboardDAO();
    private final TransactionManager transactions;

    public StaffDashboardService(TransactionManager transactions) { this.transactions = transactions; }

    public StaffDashboardDAO.Summary summary() { return transactions.inTransaction(dao::summary); }

    private final SalesReportDAO report = new SalesReportDAO();

    public SalesReportDAO.Revenue revenue() { return transactions.inTransaction(report::revenue); }

    public List<SalesReportDAO.DailyRevenue> revenueByDay() { return transactions.inTransaction(report::revenueByDay); }

    public List<SalesReportDAO.StatusCount> ordersByStatus() { return transactions.inTransaction(report::ordersByStatus); }

    public List<SalesReportDAO.TopProduct> topProducts() { return transactions.inTransaction(c -> report.topProducts(c, 5)); }
}
