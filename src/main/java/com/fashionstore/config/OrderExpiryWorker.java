// Gói cấu hình và tác vụ nền của ứng dụng.
package com.fashionstore.config;

import com.fashionstore.service.OrderService;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

// Định kỳ hủy đơn VNPay không được trả tiền. Liên kết thanh toán sống 15 phút, chờ 30 phút cho IPN đến trễ.
public final class OrderExpiryWorker implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(OrderExpiryWorker.class.getName());
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "fashion-order-expiry");
        thread.setDaemon(true);
        return thread;
    });

    // Chạy lần đầu sau 1 phút, rồi cách 5 phút một lần.
    public OrderExpiryWorker(OrderService orders) {
        executor.scheduleWithFixedDelay(() -> {
            try {
                orders.cancelExpiredVnPay(Duration.ofMinutes(30));
            } catch (RuntimeException e) {
                // Lỗi một lượt thì ghi log, lượt sau thử lại.
                LOG.warning("Order expiry cycle failed: " + e.getClass().getSimpleName());
            }
        }, 1, 5, TimeUnit.MINUTES);
    }

    // Dừng luồng khi ứng dụng tắt.
    @Override public void close() {
        executor.shutdownNow();
    }
}
