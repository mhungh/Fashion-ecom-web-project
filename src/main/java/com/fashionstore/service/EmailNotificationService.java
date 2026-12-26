package com.fashionstore.service;

import com.fashionstore.dao.EmailOutboxDAO;
import com.fashionstore.model.EmailNotification;
import com.fashionstore.util.TransactionManager;
import com.fashionstore.util.OrderEmailTemplate;
import jakarta.mail.MessagingException;
import java.util.UUID;
import java.util.logging.Logger;

public final class EmailNotificationService {
    @FunctionalInterface public interface Sender {
        void send(String recipient, String subject, String body) throws MessagingException;
    }

    private static final Logger LOG = Logger.getLogger(EmailNotificationService.class.getName());
    private final TransactionManager tx;
    private final EmailOutboxDAO dao = new EmailOutboxDAO();
    private final Sender sender;

    public EmailNotificationService(TransactionManager tx, Sender sender) {
        this.tx = tx;
        this.sender = sender;
    }

    public boolean processOne() {
        EmailNotification mail = tx.inTransaction(c -> dao.claimNext(c,UUID.randomUUID()));
        if (mail==null) return false;
        try {
            // SMTP is outside every database transaction.
            sender.send(mail.recipientEmail(),subject(mail),body(mail));
        } catch (MessagingException | RuntimeException e) {
            boolean updated = tx.inTransaction(c -> dao.markFailed(c,mail,"MailDeliveryFailure"));
            if (!updated) LOG.warning("Email claim expired before failure could be recorded: "+mail.id());
            return true;
        }
        boolean updated = tx.inTransaction(c -> dao.markSent(c,mail));
        if (!updated) LOG.warning("Email claim expired before delivery could be recorded: "+mail.id());
        return true;
    }

    public static String subject(EmailNotification mail) {
        return OrderEmailTemplate.subject(mail);
    }

    public static String body(EmailNotification mail) {
        return OrderEmailTemplate.render(mail);
    }
}
