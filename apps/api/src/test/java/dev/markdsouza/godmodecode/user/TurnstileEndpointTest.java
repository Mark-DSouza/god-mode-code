package dev.markdsouza.godmodecode.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import dev.markdsouza.godmodecode.AbstractIntegrationTest;
import dev.markdsouza.godmodecode.integrity.ClientAddress;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * The challenge widget in front of identity creation, through the HTTP
 * boundary.
 *
 * Cloudflare's verification endpoint is stubbed at its own HTTP boundary, the
 * same way the judge is: it passes exactly one token and fails every other.
 */
class TurnstileEndpointTest extends AbstractIntegrationTest {

    private static final String PASSING_TOKEN = "a-token-cloudflare-vouches-for";
    private static final String SECRET = "the-turnstile-secret";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final AtomicReference<JsonNode> LAST_VERIFICATION = new AtomicReference<>();
    private static final HttpServer SITEVERIFY = startSiteverify();

    @DynamicPropertySource
    static void pointAtTheStubSiteverify(DynamicPropertyRegistry registry) {
        registry.add("gmc.turnstile.secret-key", () -> SECRET);
        registry.add(
                "gmc.turnstile.verify-url",
                () -> "http://127.0.0.1:" + SITEVERIFY.getAddress().getPort() + "/siteverify");
    }

    @Autowired
    TestRestTemplate http;

    @Test
    @DisplayName("a visitor the widget vouches for becomes an Unclaimed User")
    void aVouchedForVisitorIsCreated() {
        ResponseEntity<User> response = arrive(PASSING_TOKEN, "198.51.100.7");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        // The visitor's address goes along, so Cloudflare judges the same
        // client the widget saw.
        assertThat(LAST_VERIFICATION.get().path("secret").asText()).isEqualTo(SECRET);
        assertThat(LAST_VERIFICATION.get().path("response").asText()).isEqualTo(PASSING_TOKEN);
        assertThat(LAST_VERIFICATION.get().path("remoteip").asText()).isEqualTo("198.51.100.7");
    }

    @Test
    @DisplayName("no widget token, no User")
    void noTokenIsRefused() {
        assertThat(arrive(null, "198.51.100.8").getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("a token Cloudflare will not vouch for is no better than none")
    void aFailingTokenIsRefused() {
        assertThat(arrive("forged", "198.51.100.9").getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private ResponseEntity<User> arrive(String token, String address) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(ClientAddress.HEADER, address);
        if (token != null) headers.set("X-Turnstile-Token", token);
        return http.exchange("/api/users", HttpMethod.POST, new HttpEntity<>(headers), User.class);
    }

    private static HttpServer startSiteverify() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/siteverify", exchange -> {
                JsonNode request = JSON.readTree(exchange.getRequestBody().readAllBytes());
                LAST_VERIFICATION.set(request);
                boolean success = PASSING_TOKEN.equals(request.path("response").asText());
                byte[] body = ("{\"success\":" + success + "}").getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (exchange) {
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException("could not start the stub siteverify", e);
        }
    }
}
