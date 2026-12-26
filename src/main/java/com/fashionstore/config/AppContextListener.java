package com.fashionstore.config;

import com.fashionstore.util.TransactionManager;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.EmailNotificationService;
import com.fashionstore.util.MailUtil;
import com.fashionstore.controller.customer.CartServlet;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import java.sql.Connection;
import java.sql.SQLException;

public final class AppContextListener implements ServletContextListener {
    public static final String DATA_SOURCE_KEY = "dataSource";
    public static final String TRANSACTION_MANAGER_KEY = "transactionManager";
    private static final String EMAIL_WORKER_KEY = "emailWorker";

    @Override public void contextInitialized(ServletContextEvent event) {
        var mail = MailConfig.fromEnvironment(System.getenv());
        HikariDataSource dataSource = DataSourceProvider.create(AppConfig.fromEnvironment(System.getenv()));
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.isValid(5)) throw new SQLException("Connection validation failed");
            try (var statement = connection.prepareStatement("SELECT 1 FROM email_outbox WHERE false");
                 var ignored = statement.executeQuery()) { /* Verify migration V009 before accepting orders. */ }
            event.getServletContext().setAttribute(DATA_SOURCE_KEY, dataSource);
            TransactionManager tx = new TransactionManager(dataSource);
            event.getServletContext().setAttribute(TRANSACTION_MANAGER_KEY, tx);
            event.getServletContext().setAttribute(CartServlet.CATALOG_ACCESS_KEY, new CatalogService(tx));
            if (mail.isPresent()) {
                MailUtil sender = new MailUtil(mail.get());
                event.getServletContext().setAttribute(EMAIL_WORKER_KEY,
                        new EmailWorker(new EmailNotificationService(tx,sender::sendMail)));
            }
        } catch (SQLException | RuntimeException e) {
            stopEmailWorker(event);
            event.getServletContext().removeAttribute(DATA_SOURCE_KEY);
            event.getServletContext().removeAttribute(TRANSACTION_MANAGER_KEY);
            event.getServletContext().removeAttribute(CartServlet.CATALOG_ACCESS_KEY);
            dataSource.close();
            throw new IllegalStateException("Database startup validation failed; verify environment, TLS and network", e);
        }
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        stopEmailWorker(event);
        Object value = event.getServletContext().getAttribute(DATA_SOURCE_KEY);
        event.getServletContext().removeAttribute(TRANSACTION_MANAGER_KEY);
            event.getServletContext().removeAttribute(CartServlet.CATALOG_ACCESS_KEY);
        event.getServletContext().removeAttribute(DATA_SOURCE_KEY);
        if (value instanceof HikariDataSource dataSource) dataSource.close();
    }

    private void stopEmailWorker(ServletContextEvent event) {
        Object worker = event.getServletContext().getAttribute(EMAIL_WORKER_KEY);
        event.getServletContext().removeAttribute(EMAIL_WORKER_KEY);
        if (worker instanceof EmailWorker emailWorker) emailWorker.close();
    }
}
