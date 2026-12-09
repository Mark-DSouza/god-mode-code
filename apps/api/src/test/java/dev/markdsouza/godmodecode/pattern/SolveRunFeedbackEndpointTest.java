package dev.markdsouza.godmodecode.pattern;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.markdsouza.godmodecode.Browser;
import dev.markdsouza.godmodecode.judge.Verdict;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * What a Solve Run tells the player when it does not pass, driven through the
 * HTTP boundary with the judge stubbed at its own.
 *
 * The rule is the one competitive programming converged on: an Example Test's
 * failure is shown in full, because the player has already seen that case; a
 * Hidden Test's failure is a count and nothing more (CONTEXT.md). Every test
 * here reads the raw response body as well as the typed one, because "never
 * leaks" is a claim about every byte that goes back, not about the fields a
 * record happens to declare.
 */
class SolveRunFeedbackEndpointTest extends JudgedIntegrationTest {

    private static final String HASH_MAP = "hash-map-seen-lookup";

    /** A wrong answer of a plausible shape: values rather than indices. */
    private static final String WRONG =
            """
                seen = {}
                for index, number in enumerate(numbers):
                    if target - number in seen:
                        return [number, target - number]
                    seen[number] = index
                return []\
            """;

    @Autowired
    TestRestTemplate http;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ObjectMapper json;

    @BeforeEach
    void theCatalogueIsActivated() {
        StubJudge.answers(HASH_MAP, "passed", 6, 6);
        StubJudge.answers("sliding-window-longest-unique", "passed", 6, 6);
        http.postForObject("/api/patterns/activations", null, PatternActivation[].class);
    }

    @Test
    @DisplayName("a failed Example Test comes back with its input and expected output in full")
    void aFailedExampleTestIsRevealedInFull() throws Exception {
        StubJudge.answers(HASH_MAP, """
                {"patternId":"hash-map-seen-lookup","verdict":"failed","testsPassed":1,"testsTotal":6,
                 "durationMillis":120,
                 "detail":"the pair is the first two numbers: expected [0, 1], got [7, 2]",
                 "exampleTestFailures":[
                   {"name":"the pair is the first two numbers","detail":"expected [0, 1], got [7, 2]"}],
                 "hiddenTestsFailed":4}
                """);

        String body = submit(WRONG);
        SolveRun run = json.readValue(body, SolveRun.class);

        assertThat(run.verdict()).isEqualTo(Verdict.FAILED);
        // The case the player was shown before they started, quoted back
        // whole — the call, the answer it needed, and what came back instead.
        assertThat(run.feedback().exampleTestFailures())
                .containsExactly(new ExampleTestFailure(
                        "the pair is the first two numbers",
                        "pair_sum([2, 7, 11, 15], 9)",
                        "[0, 1]",
                        "expected [0, 1], got [7, 2]"));
        // Two Example Tests and four Hidden Tests: every Hidden Test failed,
        // and that is all anybody is told about them.
        assertThat(run.feedback().hiddenTestsFailed()).isEqualTo(4);
        assertThat(run.feedback().hiddenTestsTotal()).isEqualTo(4);
        assertThat(body).doesNotContain("pair_sum([3, 2, 4], 6)", "the pair is not the first two numbers");
    }

    @Test
    @DisplayName("a failed Hidden Test is only ever a count, whatever the judge says about it")
    void aFailedHiddenTestIsOnlyACount() throws Exception {
        // Both Example Tests pass and two Hidden Tests do not. The judge is
        // made to overshare — a Hidden Test in its free-text detail, and one
        // named as though it were an Example Test — so that what comes back is
        // shown to be decided by the backend's rule rather than the judge's
        // manners.
        StubJudge.answers(HASH_MAP, """
                {"patternId":"hash-map-seen-lookup","verdict":"failed","testsPassed":4,"testsTotal":6,
                 "durationMillis":120,
                 "detail":"the same value twice: pair_sum([3, 3], 6) expected [0, 1], got [0, 0]",
                 "exampleTestFailures":[
                   {"name":"the same value twice","detail":"pair_sum([3, 3], 6) expected [0, 1], got [0, 0]"}],
                 "hiddenTestsFailed":2}
                """);

        String body = submit(WRONG);
        SolveRun run = json.readValue(body, SolveRun.class);

        assertThat(run.verdict()).isEqualTo(Verdict.FAILED);
        assertThat(run.feedback().exampleTestFailures()).isEmpty();
        assertThat(run.feedback().hiddenTestsFailed()).isEqualTo(2);
        assertThat(run.feedback().hiddenTestsTotal()).isEqualTo(4);
        // Not its name, not its input, not its expected output, and not what
        // the submission returned for it.
        assertThat(body).doesNotContain("the same value twice", "pair_sum([3, 3], 6)", "[0, 0]");
    }

    @Test
    @DisplayName("an Error Verdict names the exception type and nothing the exception said")
    void anErrorVerdictNamesTheExceptionType() throws Exception {
        StubJudge.answers(HASH_MAP, """
                {"patternId":"hash-map-seen-lookup","verdict":"error","testsPassed":0,"testsTotal":6,
                 "durationMillis":120,
                 "detail":"Traceback (most recent call last):\\n  File \\"solution.py\\", line 3\\nNameError: name 'sen' is not defined"}
                """);

        String body = submit(WRONG);
        SolveRun run = json.readValue(body, SolveRun.class);

        assertThat(run.verdict()).isEqualTo(Verdict.ERROR);
        assertThat(run.feedback().fault()).isEqualTo("NameError");
        // The type and not the message: a message is where a value would be.
        assertThat(body).doesNotContain("name 'sen'", "Traceback");
        assertThat(run.feedback().exampleTestFailures()).isEmpty();
        assertThat(run.feedback().hiddenTestsFailed()).isZero();
    }

    @Test
    @DisplayName("an Error the judge raised on its own limits names no exception at all")
    void anErrorOnALimitNamesNoException() throws Exception {
        StubJudge.answers(HASH_MAP, """
                {"patternId":"hash-map-seen-lookup","verdict":"error","testsPassed":3,"testsTotal":6,
                 "durationMillis":120,"detail":"execution exceeded the 128m memory cap"}
                """);

        SolveRun run = json.readValue(submit(WRONG), SolveRun.class);

        assertThat(run.verdict()).isEqualTo(Verdict.ERROR);
        assertThat(run.feedback().fault()).isNull();
    }

    @Test
    @DisplayName("a Timeout is its own Verdict, not a failure, and reports no failed tests")
    void aTimeoutIsItsOwnVerdict() throws Exception {
        StubJudge.answers(HASH_MAP, """
                {"patternId":"hash-map-seen-lookup","verdict":"timeout","testsPassed":0,"testsTotal":6,
                 "durationMillis":10000,"detail":"execution did not finish within 10s"}
                """);

        String body = submit(WRONG);
        SolveRun run = json.readValue(body, SolveRun.class);

        assertThat(run.verdict()).isEqualTo(Verdict.TIMEOUT);
        assertThat(run.feedback().fault()).isNull();
        assertThat(run.feedback().exampleTestFailures()).isEmpty();
        assertThat(run.feedback().hiddenTestsFailed()).isZero();
    }

    @Test
    @DisplayName("a Passed Verdict has nothing to explain")
    void aPassedVerdictHasNothingToExplain() throws Exception {
        StubJudge.answers(HASH_MAP, "passed", 6, 6);

        SolveRun run = json.readValue(submit(WRONG), SolveRun.class);

        assertThat(run.verdict()).isEqualTo(Verdict.PASSED);
        assertThat(run.feedback()).isEqualTo(new SolveFeedback(java.util.List.of(), 0, 4, null));
    }

    private String submit(String source) {
        Browser browser = Browser.arrivingAt(http);
        SolveChallenge challenge = browser.isHanded(HASH_MAP);
        Browser.rewind(jdbc, challenge, Duration.ofMinutes(2));
        ResponseEntity<String> response =
                browser.submits(Browser.wrote(challenge, source, Duration.ofMinutes(1)), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }
}
