package com.fashionstore.config;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class MailConfigTest {
    @Test void disabledByDefault() {
        assertTrue(MailConfig.fromEnvironment(Map.of()).isEmpty());
    }

    @Test void permitsLocalCaptureWithoutCredentials() {
        var config=MailConfig.fromEnvironment(Map.of("MAIL_ENABLED","true","MAIL_HOST","127.0.0.1",
                "MAIL_PORT","1025","MAIL_SECURITY","none","MAIL_FROM","store@example.invalid")).orElseThrow();
        assertEquals(1025,config.port());
        assertEquals("none",config.security());
    }

    @Test void preventsAccidentalRemoteDeliveryOutsideProduction() {
        Map<String,String> env=new HashMap<>(Map.of("MAIL_ENABLED","true","MAIL_HOST","smtp.example.invalid",
                "MAIL_FROM","store@example.invalid","MAIL_USERNAME","mail-user","MAIL_PASSWORD","demo-secret"));
        assertThrows(IllegalStateException.class,()->MailConfig.fromEnvironment(env));
        env.put("MAIL_REDIRECT_TO","test@example.invalid");
        var config=MailConfig.fromEnvironment(env).orElseThrow();
        assertEquals("starttls",config.security());
        assertFalse(config.toString().contains("demo-secret"));
        env.put("MAIL_SECURITY","none");
        assertThrows(IllegalStateException.class,()->MailConfig.fromEnvironment(env));
    }
    @Test void brevoRequiresKeyAndRedirectInDevelopment() {
        var env = new HashMap<>(Map.of("MAIL_ENABLED","true","MAIL_TRANSPORT","brevo",
                "MAIL_FROM","store@example.invalid","MAIL_API_KEY","fixture-api-key"));
        assertThrows(IllegalStateException.class, () -> MailConfig.fromEnvironment(env));
        env.put("MAIL_REDIRECT_TO","test@example.invalid");
        var config = MailConfig.fromEnvironment(env).orElseThrow();
        assertEquals("brevo",config.transport());
        assertTrue(config.host().isEmpty());
        assertFalse(config.toString().contains("fixture-api-key"));
        env.remove("MAIL_API_KEY");
        assertThrows(IllegalStateException.class, () -> MailConfig.fromEnvironment(env));
    }

    @Test void developmentBrevoCanExplicitlyDeliverToCustomer() {
        var env = new HashMap<>(Map.of("MAIL_ENABLED","true","MAIL_TRANSPORT","brevo",
                "APP_ENV","development","MAIL_FROM","store@example.invalid",
                "MAIL_API_KEY","fixture-key","MAIL_ALLOW_CUSTOMER_EMAIL","true"));
        assertTrue(MailConfig.fromEnvironment(env).orElseThrow().redirectTo().isEmpty());
        env.put("MAIL_REDIRECT_TO","tester@example.invalid");
        assertThrows(IllegalStateException.class, () -> MailConfig.fromEnvironment(env));
        env.remove("MAIL_REDIRECT_TO");
        for (String mode : new String[]{"local","test"}) {
            env.put("APP_ENV",mode);
            assertThrows(IllegalStateException.class, () -> MailConfig.fromEnvironment(env));
        }
        env.put("APP_ENV","development");
        for (String flag : new String[]{"false","typo"}) {
            env.put("MAIL_ALLOW_CUSTOMER_EMAIL",flag);
            assertThrows(IllegalStateException.class, () -> MailConfig.fromEnvironment(env));
        }
    }

    @Test void productionBrevoUsesActualRecipientWithoutRedirect() {
        var env = new HashMap<>(Map.of("MAIL_ENABLED","true","MAIL_TRANSPORT","brevo",
                "APP_ENV","production","MAIL_FROM","store@example.invalid","MAIL_API_KEY","fixture"));
        assertTrue(MailConfig.fromEnvironment(env).orElseThrow().redirectTo().isEmpty());
        env.put("MAIL_REDIRECT_TO","test@example.invalid");
        assertThrows(IllegalStateException.class, () -> MailConfig.fromEnvironment(env));
    }

    @Test void unknownTransportIsRejected() {
        assertThrows(IllegalStateException.class, () -> MailConfig.fromEnvironment(
                Map.of("MAIL_ENABLED","true","MAIL_TRANSPORT","typo")));
    }
}
