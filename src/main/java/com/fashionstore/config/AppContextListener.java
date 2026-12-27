package com.fashionstore.config;

import com.fashionstore.util.ConnectionPool;
import com.fashionstore.util.TransactionManager;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.EmailNotificationService;
import com.fashionstore.util.MailUtil;
import com.fashionstore.controller.customer.CartServlet;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import java.sql.Connection;
import java.sql.SQLException;

public final class AppContextListener implements ServletContextListener {
    public static final String TRANSACTION_MANAGER_KEY = "transactionManager";
    private static final String EMAIL_WORKER_KEY = "emailWorker";

    @Override public void contextInitialized(ServletContextEvent event) {
        // Đọc cấu hình thư trước, sai cấu hình thì dừng sớm.
        var mail = MailConfig.fromEnvironment(System.getenv());
        // Tomcat đọc trực tiếp DB_URL, vì vậy URL phải ghi rõ chế độ TLS.
        AppConfig config = AppConfig.fromEnvironment(System.getenv());
        if (!config.dbUrl().equals(System.getenv("DB_URL")))
            throw new IllegalStateException("Set DB_URL with an explicit sslmode");
        ConnectionPool pool = ConnectionPool.getInstance();
        // Tomcat nhận lại kết nối kể cả khi kiểm tra thất bại.
        try (Connection c = pool.getConnection()) {
            if (!c.isValid(5)) throw new SQLException("Connection validation failed");
            // Báo lỗi ngay khi khởi động nếu quên chạy migration V009.
            try (var statement = c.prepareStatement("SELECT 1 FROM email_outbox WHERE false");
                 var ignored = statement.executeQuery()) { }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot connect to jdbc/fashionstore", e);
        }

        // Các servlet dùng chung bộ quản lý giao dịch, mỗi giao dịch mượn kết nối riêng.
        TransactionManager tx = new TransactionManager(pool);
        var context = event.getServletContext();
        context.setAttribute(TRANSACTION_MANAGER_KEY, tx);
        context.setAttribute(CartServlet.CATALOG_ACCESS_KEY, new CatalogService(tx));
        // Luồng nền gửi thư đã xếp trong outbox, chỉ chạy khi MAIL_ENABLED=true.
        if (mail.isPresent()) {
            MailUtil sender = new MailUtil(mail.get());
            context.setAttribute(EMAIL_WORKER_KEY, new EmailWorker(new EmailNotificationService(tx, sender::sendMail)));
        }
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        stopEmailWorker(event);
        // Tomcat đóng DataSource khi dừng ứng dụng.
        event.getServletContext().removeAttribute(CartServlet.CATALOG_ACCESS_KEY);
        event.getServletContext().removeAttribute(TRANSACTION_MANAGER_KEY);
    }

    private void stopEmailWorker(ServletContextEvent event) {
        Object worker = event.getServletContext().getAttribute(EMAIL_WORKER_KEY);
        event.getServletContext().removeAttribute(EMAIL_WORKER_KEY);
        if (worker instanceof EmailWorker emailWorker) emailWorker.close();
    }
}
