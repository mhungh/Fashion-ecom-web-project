package com.fashionstore.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;

@WebListener
public class CatalogJdbcListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException("Missing PostgreSQL JDBC driver", ex);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        // Chỉ gỡ driver thuộc WAR này, giữ nguyên driver dùng chung của Tomcat.
        var drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() != getClass().getClassLoader()) continue;
            try {
                DriverManager.deregisterDriver(driver);
            } catch (SQLException ex) {
                event.getServletContext().log("Cannot deregister JDBC driver", ex);
            }
        }
    }
}
