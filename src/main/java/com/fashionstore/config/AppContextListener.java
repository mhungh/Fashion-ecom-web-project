package com.fashionstore.config;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

public final class AppContextListener implements ServletContextListener {
    public static final String DATA_SOURCE_KEY = "dataSource";

    @Override public void contextInitialized(ServletContextEvent event) {
        HikariDataSource dataSource = DataSourceProvider.create(AppConfig.fromEnvironment(System.getenv()));
        event.getServletContext().setAttribute(DATA_SOURCE_KEY, dataSource);
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        Object value = event.getServletContext().getAttribute(DATA_SOURCE_KEY);
        if (value instanceof HikariDataSource dataSource) dataSource.close();
    }
}
