package com.fashionstore.config;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record MailConfig(String host, int port, String security, String from,
                         String username, String password, String redirectTo,
                         String transport, String apiKey) {
    public MailConfig(String host, int port, String security, String from,
                      String username, String password, String redirectTo) {
        this(host, port, security, from, username, password, redirectTo, "smtp", "");
    }

    public static Optional<MailConfig> fromEnvironment(Map<String,String> env) {
        String enabled = env.getOrDefault("MAIL_ENABLED", "false").trim().toLowerCase(Locale.ROOT);
        if ("false".equals(enabled)) return Optional.empty();
        if (!"true".equals(enabled)) throw new IllegalStateException("MAIL_ENABLED must be true or false");
        String transport = env.getOrDefault("MAIL_TRANSPORT", "smtp").trim().toLowerCase(Locale.ROOT);
        if (!Set.of("smtp", "brevo").contains(transport))
            throw new IllegalStateException("MAIL_TRANSPORT must be smtp or brevo");
        String mode = env.getOrDefault("APP_ENV","development").trim();
        boolean production = "production".equals(mode);
        String from = address(required(env,"MAIL_FROM"));
        String redirect = env.getOrDefault("MAIL_REDIRECT_TO","").trim();
        if (!redirect.isEmpty()) redirect = address(redirect);
        if (production && !redirect.isEmpty())
            throw new IllegalStateException("MAIL_REDIRECT_TO is for non-production testing only");
        if ("brevo".equals(transport)) {
            String allow = env.getOrDefault("MAIL_ALLOW_CUSTOMER_EMAIL","false").trim().toLowerCase(Locale.ROOT);
            if (!Set.of("true","false").contains(allow))
                throw new IllegalStateException("MAIL_ALLOW_CUSTOMER_EMAIL must be true or false");
            boolean direct = "true".equals(allow);
            if (direct && !redirect.isEmpty())
                throw new IllegalStateException("Remove MAIL_REDIRECT_TO when MAIL_ALLOW_CUSTOMER_EMAIL is true");
            if (direct && !production && !"development".equals(mode))
                throw new IllegalStateException("Direct Brevo delivery is not allowed in local/test mode");
            if (!production && redirect.isEmpty() && !direct)
                throw new IllegalStateException("Set MAIL_REDIRECT_TO or explicitly enable MAIL_ALLOW_CUSTOMER_EMAIL in development");
            return Optional.of(new MailConfig("",0,"",from,"","",redirect,
                    transport,required(env,"MAIL_API_KEY")));
        }
        String host = required(env, "MAIL_HOST");
        String security = env.getOrDefault("MAIL_SECURITY", "starttls").trim().toLowerCase(Locale.ROOT);
        if (!Set.of("starttls","ssl","none").contains(security))
            throw new IllegalStateException("MAIL_SECURITY must be starttls, ssl or none");
        int port;
        try {
            port = Integer.parseInt(env.getOrDefault("MAIL_PORT", security.equals("ssl") ? "465" : "587").trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("MAIL_PORT must be an integer");
        }
        if (port<1 || port>65535) throw new IllegalStateException("Invalid MAIL_PORT");
        boolean local = Set.of("localhost","127.0.0.1","::1").contains(host.toLowerCase(Locale.ROOT));
        String username = env.getOrDefault("MAIL_USERNAME","").trim();
        String password = env.getOrDefault("MAIL_PASSWORD","");
        if (username.isEmpty()!=password.isEmpty()) throw new IllegalStateException("Incomplete SMTP credentials");
        if (security.equals("none") && (!local || production || !username.isEmpty()))
            throw new IllegalStateException("Plain SMTP is only allowed for unauthenticated local testing");
        if (!local && username.isEmpty()) throw new IllegalStateException("Remote SMTP requires credentials");

        if (!production && !local && redirect.isEmpty())
            throw new IllegalStateException("Set MAIL_REDIRECT_TO for remote SMTP outside production");
        return Optional.of(new MailConfig(host,port,security,from,username,password,redirect));
    }

    private static String required(Map<String,String> env, String key) {
        String value = env.getOrDefault(key,"").trim();
        if (value.isEmpty()) throw new IllegalStateException(key+" is required when mail is enabled");
        return value;
    }

    private static String address(String value) {
        try {
            InternetAddress address = new InternetAddress(value,true);
            address.validate();
            if (!value.equals(address.getAddress())) throw new AddressException("Use a single email address");
            return value;
        } catch (AddressException e) {
            throw new IllegalStateException("Invalid configured mail address");
        }
    }

    @Override public String toString() { return "MailConfig[redacted]"; }
}
