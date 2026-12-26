package com.fashionstore.service;

import com.fashionstore.dao.EmailOutboxDAO;
import com.fashionstore.model.EmailNotification;
import com.fashionstore.util.TransactionManager;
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
        String event = switch (mail.eventType()) {
            case PENDING -> "Đã tiếp nhận đơn hàng";
            case CONFIRMED -> "Đơn hàng đã được xác nhận";
            case SHIPPED -> "Đơn hàng đã xuất kho";
            default -> throw new IllegalArgumentException("Unsupported email event");
        };
        return "Fashion Store - "+event+" "+mail.orderNumber();
    }

    public static String body(EmailNotification mail) {
        String event = switch (mail.eventType()) {
            case PENDING -> "Cảm ơn bạn đã đặt hàng. Đơn hàng đang chờ nhân viên xác nhận.";
            case CONFIRMED -> "Nhân viên đã xác nhận đơn hàng của bạn và sẽ chuẩn bị xuất kho.";
            case SHIPPED -> "Đơn hàng của bạn đã được xuất kho. Vui lòng theo dõi thông tin vận chuyển.";
            default -> throw new IllegalArgumentException("Unsupported email event");
        };
        String shipping = mail.carrier()==null ? "" :
                "\nĐơn vị vận chuyển: "+mail.carrier()+"\nMã vận đơn: "+mail.trackingNumber()+"\n";
        return event+"\n\nMã đơn: "+mail.orderNumber()+"\n"+mail.itemSummary()
                +"\nTổng thanh toán: "+mail.orderTotal().toPlainString()+" VND\n"+shipping
                +"\nFashion Store";
    }
}
