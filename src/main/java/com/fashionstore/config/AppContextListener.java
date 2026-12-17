package com.fashionstore.config;

import com.fashionstore.util.TransactionManager;
import com.fashionstore.service.CatalogService;
import com.fashionstore.controller.customer.CartServlet;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import java.sql.Connection;
import java.sql.SQLException;

public final class AppContextListener implements ServletContextListener {
    public static final String DATA_SOURCE_KEY = "dataSource";
    public static final String TRANSACTION_MANAGER_KEY = "transactionManager";

    @Override public void contextInitialized(ServletContextEvent event) {
        HikariDataSource dataSource = DataSourceProvider.create(AppConfig.fromEnvironment(System.getenv()));
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.isValid(5)) throw new SQLException("Connection validation failed");
            event.getServletContext().setAttribute(DATA_SOURCE_KEY, dataSource);
            TransactionManager tx = new TransactionManager(dataSource);
            event.getServletContext().setAttribute(TRANSACTION_MANAGER_KEY, tx);
            event.getServletContext().setAttribute(CartServlet.CATALOG_ACCESS_KEY, new CatalogService(tx));
        } catch (SQLException | RuntimeException e) {
            event.getServletContext().removeAttribute(DATA_SOURCE_KEY);
            event.getServletContext().removeAttribute(TRANSACTION_MANAGER_KEY);
            event.getServletContext().removeAttribute(CartServlet.CATALOG_ACCESS_KEY);
            dataSource.close();
            throw new IllegalStateException("Database startup validation failed; verify environment, TLS and network", e);
        }
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        Object value = event.getServletContext().getAttribute(DATA_SOURCE_KEY);
        event.getServletContext().removeAttribute(TRANSACTION_MANAGER_KEY);
            event.getServletContext().removeAttribute(CartServlet.CATALOG_ACCESS_KEY);
        event.getServletContext().removeAttribute(DATA_SOURCE_KEY);
        if (value instanceof HikariDataSource dataSource) dataSource.close();
    }
}
