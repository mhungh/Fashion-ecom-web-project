package com.fashionstore.util;

import com.fashionstore.config.MailConfig;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Properties;

/** Murach-style SMTP helper; no database work or business rules. */
public final class MailUtil {
    private final MailConfig config;
    private final Session session;

    public MailUtil(MailConfig config) {
        this.config = config;
        Properties props = new Properties();
        props.setProperty("mail.smtp.host",config.host());
        props.setProperty("mail.smtp.port",String.valueOf(config.port()));
        props.setProperty("mail.smtp.auth",String.valueOf(!config.username().isEmpty()));
        props.setProperty("mail.smtp.ssl.enable",String.valueOf("ssl".equals(config.security())));
        props.setProperty("mail.smtp.starttls.enable",String.valueOf("starttls".equals(config.security())));
        props.setProperty("mail.smtp.starttls.required",String.valueOf("starttls".equals(config.security())));
        props.setProperty("mail.smtp.ssl.checkserveridentity","true");
        props.setProperty("mail.smtp.connectiontimeout","10000");
        props.setProperty("mail.smtp.timeout","10000");
        props.setProperty("mail.smtp.writetimeout","10000");
        session = Session.getInstance(props);
    }

    public void sendMail(String recipient, String subject, String body) throws MessagingException {
        String destination = config.redirectTo().isEmpty() ? recipient : config.redirectTo();
        InternetAddress to = new InternetAddress(destination,true);
        to.validate();
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(config.from(),true));
        message.setRecipient(Message.RecipientType.TO,to);
        message.setSubject(subject,StandardCharsets.UTF_8.name());
        message.setText(body, StandardCharsets.UTF_8.name(), "html");
        message.setSentDate(new Date());
        if (config.username().isEmpty()) Transport.send(message);
        else Transport.send(message,config.username(),config.password());
    }
}
