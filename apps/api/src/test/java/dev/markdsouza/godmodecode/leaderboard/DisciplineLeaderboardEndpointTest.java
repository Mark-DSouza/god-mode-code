package dev.markdsouza.godmodecode.leaderboard;

import static org.assertj.core.api.Assertions.assertThat;

import dev.markdsouza.godmodecode.AbstractIntegrationTest;
import dev.markdsouza.godmodecode.Browser;
import dev.markdsouza.godmodecode.typing.Discipline;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * A Discipline's Leaderboard, read through the HTTP boundary against a real
 * PostgreSQL — the riskiest query in the system, and the reason these tests do
 * not run against anything else.
 *
 * Unlike a Passage's board, this one cannot be isolated by giving the suite a
 * Challenge of its own: a Discipline is every Passage in it, and other suites
 * play the catalogue's. So every assertion here is about the rows of Users this
 * class created — read through {@code you}, or compared with each other — and
 * never about who is at the top. Those Users are fresh per test and have Runs
 * only on this class's own Passages, so their standing is exactly what the test
 * wrote.
 *
 * The Passages are removed again afterwards, for the reason
 * {@link PassageLeaderboardEndpointTest} gives: while they are in the catalogue
 * another suite could be dealt one.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DisciplineLeaderboardEndpointTest extends AbstractIntegrationTest {

    @Autowired
    TestRestTemplate http;

    @Autowired
    JdbcTemplate jdbc;

    /** Six Prose Passages: one more than the threshold, so a User can be just past it. */
    private final List<UUID> prose = new ArrayList<>();

    /** Quotes Passages, to show a Run in another Discipline is never counted. */
    private final List<UUID> quotes = new ArrayList<>();

    @BeforeAll
    void passagesOfThisSuitesOwn() {
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES + 1; i++) {
            prose.add(passage(Discipline.PROSE, i));
        }
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES; i++) {
            quotes.add(passage(Discipline.QUOTES, i));
        }
    }

    @AfterAll
    void theCatalogueIsPutBack() {
        for (UUID passageId : concat(prose, quotes)) {
            jdbc.update("DELETE FROM typing_runs WHERE passage_id = ?", passageId);
            jdbc.update("DELETE FROM issues WHERE passage_id = ?", passageId);
            jdbc.update("DELETE FROM passages WHERE id = ?", passageId);
        }
    }

    @Test
    @DisplayName("a User one distinct Challenge short of the threshold is unranked, and told so")
    void aUserJustBelowTheThresholdIsUnranked() {
        Browser almost = Browser.arrivingAt(http);
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES - 1; i++) {
            typed(almost, prose.get(i), 150);
        }

        DisciplineLeaderboard below = read(almost, "PROSE", "ALL_TIME");

        // Unranked rather than ranked badly: four fast Runs are not a standing,
        // and a position would be a claim the data cannot make yet.
        assertThat(below.minimumChallenges()).isEqualTo(LeaderboardService.MINIMUM_CHALLENGES);
        assertThat(below.you()).isNotNull();
        assertThat(below.you().position()).isNull();
        assertThat(below.you().challenges()).isEqualTo(LeaderboardService.MINIMUM_CHALLENGES - 1);
        assertThat(below.entries()).noneMatch(entry -> entry.user().id().equals(almost.user().id()));

        typed(almost, prose.get(LeaderboardService.MINIMUM_CHALLENGES - 1), 150);

        DisciplineLeaderboard at = read(almost, "PROSE", "ALL_TIME");

        assertThat(at.you().position()).isNotNull();
        assertThat(at.you().challenges()).isEqualTo(LeaderboardService.MINIMUM_CHALLENGES);
    }

    @Test
    @DisplayName("a User who ground one easy Passage ranks below a broader, slower User")
    void grindingOnePassageDoesNotBeatBreadth() {
        Browser grinder = Browser.arrivingAt(http);
        Browser broad = Browser.arrivingAt(http);

        // The shortcut: one Passage ground until it is fast, and the minimum
        // anywhere else. Ranked by best single Run, this User is first by sixty
        // WPM.
        for (int attempt = 0; attempt < 10; attempt++) {
            typed(grinder, prose.get(0), 110 + attempt * 5);
        }
        for (int i = 1; i < LeaderboardService.MINIMUM_CHALLENGES; i++) {
            typed(grinder, prose.get(i), 60);
        }
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES; i++) {
            typed(broad, prose.get(i), 95);
        }

        DisciplineRanking grinderRow = read(grinder, "PROSE", "ALL_TIME").you();
        DisciplineRanking broadRow = read(broad, "PROSE", "ALL_TIME").you();

        // (155 + 60 × 4) / 5 = 79, against a steady 95.
        assertThat(grinderRow.wpm()).isEqualByComparingTo("79.0");
        assertThat(broadRow.wpm()).isEqualByComparingTo("95.0");
        assertThat(broadRow.position()).isLessThan(grinderRow.position());
    }

    @Test
    @DisplayName("only each User's best Run on a Challenge feeds the average, however many attempts")
    void onlyTheBestRunPerChallengeCounts() {
        Browser persistent = Browser.arrivingAt(http);
        typed(persistent, prose.get(0), 60);
        typed(persistent, prose.get(0), 120);
        typed(persistent, prose.get(0), 90);
        typed(persistent, prose.get(0), 70);
        for (int i = 1; i < LeaderboardService.MINIMUM_CHALLENGES; i++) {
            typed(persistent, prose.get(i), 100);
        }

        DisciplineRanking row = read(persistent, "PROSE", "ALL_TIME").you();

        // Four attempts at one Passage are one Challenge, contributing their best:
        // (120 + 100 × 4) / 5. Averaging every Run would read 92.5 and count
        // eight Challenges.
        assertThat(row.challenges()).isEqualTo(LeaderboardService.MINIMUM_CHALLENGES);
        assertThat(row.wpm()).isEqualByComparingTo("104.0");
    }

    @Test
    @DisplayName("Today, This Week and All Time each count only Runs completed within them")
    void eachPeriodFiltersByCompletionTime() {
        Browser player = Browser.arrivingAt(http);
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES; i++) {
            typed(player, prose.get(i), 160, Duration.ofDays(30));
            typed(player, prose.get(i), 140, Duration.ofDays(3));
            typed(player, prose.get(i), 100, Duration.ofHours(2));
        }

        // Each window takes the best Run per Challenge from the Runs inside it,
        // so the month-old 160s count only when the window reaches back to them.
        assertThat(read(player, "PROSE", "TODAY").you().wpm()).isEqualByComparingTo("100.0");
        assertThat(read(player, "PROSE", "THIS_WEEK").you().wpm()).isEqualByComparingTo("140.0");
        assertThat(read(player, "PROSE", "ALL_TIME").you().wpm()).isEqualByComparingTo("160.0");
    }

    @Test
    @DisplayName("a User with no Runs inside the period has no row in it")
    void aUserWithNothingInThePeriodHasNoRow() {
        Browser lapsed = Browser.arrivingAt(http);
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES; i++) {
            typed(lapsed, prose.get(i), 120, Duration.ofDays(10));
        }

        assertThat(read(lapsed, "PROSE", "THIS_WEEK").you()).isNull();
        assertThat(read(lapsed, "PROSE", "ALL_TIME").you().position()).isNotNull();
    }

    @Test
    @DisplayName("Runs in another Discipline never count toward this one")
    void rankingsNeverMixDisciplines() {
        Browser both = Browser.arrivingAt(http);
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES - 1; i++) {
            typed(both, prose.get(i), 100);
        }
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES - 1; i++) {
            typed(both, quotes.get(i), 100);
        }

        // Eight distinct Challenges between the two, and still unranked in each:
        // a Quote does not make anybody better at Prose.
        DisciplineLeaderboard proseBoard = read(both, "PROSE", "ALL_TIME");
        DisciplineLeaderboard quotesBoard = read(both, "QUOTES", "ALL_TIME");

        assertThat(proseBoard.discipline()).isEqualTo(Discipline.PROSE);
        assertThat(proseBoard.you().challenges()).isEqualTo(LeaderboardService.MINIMUM_CHALLENGES - 1);
        assertThat(proseBoard.you().position()).isNull();
        assertThat(quotesBoard.discipline()).isEqualTo(Discipline.QUOTES);
        assertThat(quotesBoard.you().challenges()).isEqualTo(LeaderboardService.MINIMUM_CHALLENGES - 1);
        assertThat(quotesBoard.you().position()).isNull();
    }

    @Test
    @DisplayName("a ranked User in the top appears in the list as well as in their own row")
    void aRankedUserInTheTopIsInTheList() {
        Browser fastest = Browser.arrivingAt(http);
        for (int i = 0; i < LeaderboardService.MINIMUM_CHALLENGES; i++) {
            // At the WPM ceiling, so nobody another suite created can be above.
            typed(fastest, prose.get(i), 400);
        }

        DisciplineLeaderboard board = read(fastest, "PROSE", "ALL_TIME");

        assertThat(board.you().position()).isEqualTo(1);
        assertThat(board.entries()).contains(board.you());
        assertThat(board.entries()).hasSizeLessThanOrEqualTo(LeaderboardService.PUBLISHED);
        assertThat(board.entries()).allSatisfy(entry -> assertThat(entry.position())
                .isNotNull());
    }

    @Test
    @DisplayName("the Code Discipline is not ranked here, because a solve duration is not a WPM")
    void theCodeDisciplineIsNotRankedHere() {
        ResponseEntity<String> response =
                Browser.arrivingAt(http).reads("/api/disciplines/CODE/leaderboard", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("a browser that is nobody yet still sees the board, with no row of its own")
    void aBrowserThatIsNobodyStillSeesTheBoard() {
        ResponseEntity<DisciplineLeaderboard> response =
                http.getForEntity("/api/disciplines/PROSE/leaderboard", DisciplineLeaderboard.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // All Time when no period is asked for.
        assertThat(response.getBody().period()).isEqualTo(Period.ALL_TIME);
        assertThat(response.getBody().you()).isNull();
    }

    @Test
    @DisplayName("the board is cacheable briefly, and keyed by the browser asking")
    void theBoardIsCacheableBrieflyAndKeyedByTheBrowser() {
        HttpHeaders headers = Browser.arrivingAt(http)
                .reads("/api/disciplines/QUOTES/leaderboard?period=TODAY", DisciplineLeaderboard.class)
                .getHeaders();

        assertThat(headers.getFirst(HttpHeaders.CACHE_CONTROL)).contains("max-age=30", "public");
        assertThat(headers.getFirst(HttpHeaders.VARY)).isEqualTo(HttpHeaders.COOKIE);
    }

    private UUID passage(Discipline discipline, int index) {
        String text = ("The discipline ranking suite types " + discipline + " passage " + index + ". ")
                .repeat(14)
                .trim();
        return jdbc.queryForObject(
                """
                INSERT INTO passages (discipline, text, attribution)
                VALUES (?, ?, 'The discipline ranking suite')
                ON CONFLICT (text) DO UPDATE SET attribution = excluded.attribution
                RETURNING id
                """,
                UUID.class,
                discipline.name(),
                text);
    }

    private void typed(Browser browser, UUID passageId, int wpm) {
        typed(browser, passageId, wpm, Duration.ZERO);
    }

    /**
     * Records a Run of this User's on one of this suite's Passages, at exactly
     * this WPM, completed {@code ago} before now. Self-consistent for the reason
     * {@link PassageLeaderboardEndpointTest} gives: a minute's typing at that
     * speed, every character correct.
     */
    private void typed(Browser browser, UUID passageId, int wpm, Duration ago) {
        int correctCharacters = wpm * 5;
        UUID issueId = jdbc.queryForObject(
                """
                INSERT INTO issues (user_id, passage_id, expires_at, consumed_at)
                VALUES (?, ?, now() + interval '10 minutes', now())
                RETURNING id
                """,
                UUID.class,
                browser.user().id(),
                passageId);

        jdbc.update(
                """
                INSERT INTO typing_runs (
                    user_id, passage_id, issue_id,
                    keystrokes, correct_characters, elapsed_millis,
                    wpm, accuracy, completed_at)
                VALUES (?, ?, ?, ?, ?, 60000, ?, 100.0, now() - (? * interval '1 second'))
                """,
                browser.user().id(),
                passageId,
                issueId,
                correctCharacters,
                correctCharacters,
                wpm,
                ago.toSeconds());
    }

    private DisciplineLeaderboard read(Browser browser, String discipline, String period) {
        ResponseEntity<DisciplineLeaderboard> response = browser.reads(
                "/api/disciplines/" + discipline + "/leaderboard?period=" + period, DisciplineLeaderboard.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).as("no Leaderboard came back").isNotNull();
        return response.getBody();
    }

    private static List<UUID> concat(List<UUID> a, List<UUID> b) {
        List<UUID> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }
}
