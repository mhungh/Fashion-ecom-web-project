package com.fashionstore.config;

import com.fashionstore.service.EmailNotificationService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public final class EmailWorker implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(EmailWorker.class.getName());
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r,"fashion-email-worker");
        thread.setDaemon(true);
        return thread;
    });

    public EmailWorker(EmailNotificationService service) {
        executor.scheduleWithFixedDelay(() -> {
            try {
                for (int i=0; i<10 && !Thread.currentThread().isInterrupted(); i++)
                    if (!service.processOne()) break;
            } catch (RuntimeException e) {
                // Never log email body, credentials or SMTP responses.
                LOG.warning("Email worker cycle failed: "+e.getClass().getSimpleName());
            }
        },0,10,TimeUnit.SECONDS);
    }

    @Override public void close() {
        executor.shutdownNow();
        try {
            if (!executor.awaitTermination(5,TimeUnit.SECONDS))
                LOG.warning("Email worker stopping; any unfinished claim will expire");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
