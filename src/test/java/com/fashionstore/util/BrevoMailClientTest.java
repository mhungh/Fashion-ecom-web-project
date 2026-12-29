package com.fashionstore.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fashionstore.config.MailConfig;
import com.sun.net.httpserver.HttpServer;
import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class BrevoMailClientTest {
    @Test void sendsHtmlAndHonorsRedirectWithoutLeakingProviderResponse() throws Exception {
        var status = new AtomicInteger(201);
        var payload = new AtomicReference<JsonNode>();
        var header = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/email", exchange -> {
            try {
                header.set(exchange.getRequestHeaders().getFirst("api-key"));
                payload.set(new ObjectMapper().readTree(exchange.getRequestBody()));
                byte[] body = "private-provider-response".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status.get(),body.length);
                exchange.getResponseBody().write(body);
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            var config = MailConfig.fromEnvironment(Map.of("MAIL_ENABLED","true","MAIL_TRANSPORT","brevo",
                    "MAIL_API_KEY","fixture-key","MAIL_FROM","store@example.invalid",
                    "MAIL_REDIRECT_TO","tester@example.invalid")).orElseThrow();
            var endpoint = URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/email");
            var client = new BrevoMailClient(config,HttpClient.newHttpClient(),endpoint);
            client.sendMail("customer@example.invalid","Đơn hàng","<p>Đã nhận &amp; xử lý</p>");
            assertEquals("fixture-key",header.get());
            assertEquals("store@example.invalid",payload.get().at("/sender/email").asText());
            assertEquals("tester@example.invalid",payload.get().at("/to/0/email").asText());
            assertEquals("Đơn hàng",payload.get().get("subject").asText());
            assertEquals("<p>Đã nhận &amp; xử lý</p>",payload.get().get("htmlContent").asText());
            for (int code : new int[]{401,429,503}) {
                status.set(code);
                var error = assertThrows(MessagingException.class,
                        () -> client.sendMail("customer@example.invalid","Đơn hàng","<p>test</p>"));
                assertTrue(error.getMessage().contains(Integer.toString(code)));
                assertFalse(error.getMessage().contains("fixture-key"));
                assertFalse(error.getMessage().contains("private-provider-response"));
            }
            status.set(201);
            var production = MailConfig.fromEnvironment(Map.of("MAIL_ENABLED","true","MAIL_TRANSPORT","brevo",
                    "APP_ENV","production","MAIL_API_KEY","fixture-key","MAIL_FROM","store@example.invalid"))
                    .orElseThrow();
            new BrevoMailClient(production,HttpClient.newHttpClient(),endpoint)
                    .sendMail("customer@example.invalid","Đơn hàng","<p>test</p>");
            assertEquals("customer@example.invalid",payload.get().at("/to/0/email").asText());
            var development = MailConfig.fromEnvironment(Map.of("MAIL_ENABLED","true","MAIL_TRANSPORT","brevo",
                    "APP_ENV","development","MAIL_API_KEY","fixture-key","MAIL_FROM","store@example.invalid",
                    "MAIL_ALLOW_CUSTOMER_EMAIL","true")).orElseThrow();
            new BrevoMailClient(development,HttpClient.newHttpClient(),endpoint)
                    .sendMail("another-customer@example.invalid","Đơn hàng mới","<p>test</p>");
            assertEquals("another-customer@example.invalid",payload.get().at("/to/0/email").asText());
            assertEquals("store@example.invalid",payload.get().at("/sender/email").asText());
        } finally {
            server.stop(0);
        }
    }
}
