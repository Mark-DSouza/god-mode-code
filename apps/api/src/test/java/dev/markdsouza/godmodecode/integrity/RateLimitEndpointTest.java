package dev.markdsouza.godmodecode.integrity;

import static org.assertj.core.api.Assertions.assertThat;

import dev.markdsouza.godmodecode.AbstractIntegrationTest;
import dev.markdsouza.godmodecode.Browser;
import dev.markdsouza.godmodecode.pattern.SolveRunSubmission;
import dev.markdsouza.godmodecode.typing.Discipline;
import dev.markdsouza.godmodecode.typing.TypingRunSubmission;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

/**
 * Rate limits, driven through the HTTP boundary.
 *
 * The allowances here are tiny so a test can exhaust one in a handful of
 * requests; the deployed figures live in application.yaml. Every test arrives
 * from addresses nobody else in this class uses, because the counters live as
 * long as the application does and are shared by every test in it.
 */
@TestPropertySource(
        properties = {
            "gmc.rate-limits.unclaimed-users.per-address=3",
            "gmc.rate-limits.challenges.per-user=3",
            "gmc.rate-limits.challenges.per-address=5",
            "gmc.rate-limits.typing-runs.per-user=2",
            "gmc.rate-limits.typing-runs.per-address=3",
            "gmc.rate-limits.solve-runs.per-user=1",
            "gmc.rate-limits.solve-runs.per-address=2",
        })
class RateLimitEndpointTest extends AbstractIntegrationTest {

    /** Documentation addresses (RFC 5737), one per call, never reused. */
    private static final AtomicInteger NEXT_ADDRESS = new AtomicInteger(1);

    @Autowired
    TestRestTemplate http;

    @Test
    @DisplayName("Unclaimed Users are created a few at a time per source address, and no faster")
    void unclaimedUserCreationIsLimitedPerAddress() {
        String farm = freshAddress();

        for (int i = 0; i < 3; i++) {
            assertThat(Browser.arrives(http, farm).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        }

        // The binding limit (ADR-0007): once guests are ranked, minting
        // identities is the way to fill a Leaderboard.
        ResponseEntity<?> refused = Browser.arrives(http, farm);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(refused.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isNotBlank();

        // Somebody else arriving is unaffected.
        assertThat(Browser.arrives(http, freshAddress()).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    @DisplayName("Challenges are issued to one User a few at a time, Passages and Patterns alike")
    void challengeIssuingIsLimitedPerUser() {
        Browser browser = Browser.arrivingAt(http, freshAddress());

        assertThat(browser.asksFor(Discipline.QUOTES).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(browser.asksFor(Discipline.PROSE).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        // Whether this Pattern exists does not matter: asking is what counts.
        assertThat(browser.asksFor("no-such-pattern", Void.class).getStatusCode())
                .isNotEqualTo(HttpStatus.TOO_MANY_REQUESTS);

        assertThat(browser.asksFor(Discipline.QUOTES).getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    @DisplayName("Challenges are issued to one source address a few at a time, however many Users it holds")
    void challengeIssuingIsLimitedPerAddress() {
        String shared = freshAddress();
        Browser first = Browser.arrivingAt(http, shared);
        Browser second = Browser.arrivingAt(http, shared);

        for (int i = 0; i < 3; i++) {
            assertThat(first.asksFor(Discipline.QUOTES).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        }
        for (int i = 0; i < 2; i++) {
            assertThat(second.asksFor(Discipline.QUOTES).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        }

        // Within the second User's own allowance, past the address's.
        assertThat(second.asksFor(Discipline.QUOTES).getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(Browser.arrivingAt(http, freshAddress()).asksFor(Discipline.QUOTES).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    @DisplayName("Typing Runs are submitted a few at a time, per User and per source address")
    void typingRunSubmissionIsLimited() {
        String shared = freshAddress();
        Browser first = Browser.arrivingAt(http, shared);
        Browser second = Browser.arrivingAt(http, shared);

        // Whether the Run would survive Verification does not matter:
        // submitting is what counts, refused or not.
        assertThat(first.submits(inventedTypingRun(), Rejection.class).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(first.submits(inventedTypingRun(), Rejection.class).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(first.submits(inventedTypingRun(), Rejection.class).getStatusCode())
                .as("per User")
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);

        // Three from this address so far, counting the one refused above.
        assertThat(second.submits(inventedTypingRun(), Rejection.class).getStatusCode())
                .as("per address")
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    @DisplayName("Solve Runs — the one thing that costs real work — are held tightest of all")
    void solveRunSubmissionIsLimited() {
        String shared = freshAddress();
        Browser first = Browser.arrivingAt(http, shared);
        Browser second = Browser.arrivingAt(http, shared);

        assertThat(first.submits(inventedSolveRun(), Void.class).getStatusCode())
                .isNotEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(first.submits(inventedSolveRun(), Void.class).getStatusCode())
                .as("per User")
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(second.submits(inventedSolveRun(), Void.class).getStatusCode())
                .as("per address")
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    private static String freshAddress() {
        int n = NEXT_ADDRESS.getAndIncrement();
        return "203.0." + (n / 250) + "." + (n % 250 + 1);
    }

    private static TypingRunSubmission inventedTypingRun() {
        Instant now = Instant.now();
        return new TypingRunSubmission(UUID.randomUUID(), "anything", 8, now.minusSeconds(30), now);
    }

    private static SolveRunSubmission inventedSolveRun() {
        Instant now = Instant.now();
        return new SolveRunSubmission(UUID.randomUUID(), "return 1", 8, now.minusSeconds(30), now);
    }
}
