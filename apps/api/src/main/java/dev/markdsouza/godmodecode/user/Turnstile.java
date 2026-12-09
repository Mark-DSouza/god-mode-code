package dev.markdsouza.godmodecode.user;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cloudflare Turnstile, the challenge widget in front of identity creation.
 *
 * Rate limiting bounds how fast one address can mint Unclaimed Users; this is
 * what makes each one cost a browser that passes Cloudflare's checks rather than
 * a line of curl (ADR-0007).
 *
 * A blank secret means no widget is configured for this environment — every
 * local and CI run until one is provisioned, the same stance sign-in takes
 * (ADR-0011) — and everybody passes. A configured one fails closed: if
 * Cloudflare cannot be asked, nobody new gets in, because the widget in the
 * browser is down too.
 */
@Component
class Turnstile {

    /** The header the SPA carries the widget's token in. */
    static final String HEADER = "X-Turnstile-Token";

    private static final Logger log = LoggerFactory.getLogger(Turnstile.class);
    private static final Duration DEADLINE = Duration.ofSeconds(5);

    private final String secretKey;
    private final RestClient siteverify;

    Turnstile(
            @Value("${gmc.turnstile.secret-key:}") String secretKey,
            @Value("${gmc.turnstile.verify-url:https://challenges.cloudflare.com/turnstile/v0/siteverify}")
                    String verifyUrl) {
        this.secretKey = secretKey;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(DEADLINE).build());
        factory.setReadTimeout(DEADLINE);
        this.siteverify = RestClient.builder().baseUrl(verifyUrl).requestFactory(factory).build();
    }

    /** Whether Cloudflare vouches for the browser that produced this token. */
    boolean vouchesFor(String token, String clientAddress) {
        if (secretKey.isBlank()) {
            return true;
        }
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            JsonNode verdict = siteverify
                    .post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("secret", secretKey, "response", token, "remoteip", clientAddress))
                    .retrieve()
                    .body(JsonNode.class);
            return verdict != null && verdict.path("success").asBoolean(false);
        } catch (RestClientException e) {
            log.warn("Turnstile verification could not be completed; refusing to create a User", e);
            return false;
        }
    }
}
