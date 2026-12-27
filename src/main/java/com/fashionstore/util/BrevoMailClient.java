package com.fashionstore.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fashionstore.config.MailConfig;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Transactional HTML email via HTTPS; uses the existing outbox retry policy. */
final class BrevoMailClient {
    private static final URI ENDPOINT = URI.create("https://api.brevo.com/v3/smtp/email");
    private static final ObjectMapper JSON = new ObjectMapper();
    private final MailConfig config;
    private final HttpClient client;
    private final URI endpoint;

    BrevoMailClient(MailConfig config) {
        this(config, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER).build(), ENDPOINT);
    }

    // Package-only injection for isolated HTTP tests; no configurable production URL.
    BrevoMailClient(MailConfig config, HttpClient client, URI endpoint) {
        this.config = config;
        this.client = client;
        this.endpoint = endpoint;
    }

    void sendMail(String recipient, String subject, String body) throws MessagingException {
        String destination = config.redirectTo().isEmpty() ? recipient : config.redirectTo();
        InternetAddress to = new InternetAddress(destination, true);
        to.validate();
        if (!destination.equals(to.getAddress()))
            throw new MessagingException("Expected a single recipient address");
        try {
            String payload = JSON.writeValueAsString(Map.of(
                    "sender", Map.of("name", "Fashion Store", "email", config.from()),
                    "to", List.of(Map.of("email", destination)),
                    "subject", subject,
                    "htmlContent", body));
            HttpRequest request = HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofSeconds(20))
                    .header("api-key", config.apiKey())
                    .header("accept", "application/json")
                    .header("content-type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            // Never log the API key, response body, recipient or message content.
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() != 201)
                throw new MessagingException("Brevo request rejected: HTTP " + response.statusCode());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new MessagingException("Brevo delivery interrupted");
        } catch (IOException e) {
            throw new MessagingException("Brevo transport failure");
        }
    }
}
