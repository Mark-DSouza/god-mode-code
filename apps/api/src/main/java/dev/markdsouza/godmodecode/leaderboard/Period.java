package dev.markdsouza.godmodecode.leaderboard;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * How far back a Discipline's Leaderboard looks, by when each Run was completed.
 *
 * Rolling windows rather than calendar ones. "Today" for a site with players in
 * every timezone has no single midnight, and a calendar window empties the board
 * for everybody at once; the last twenty-four hours means the same thing
 * wherever the asker is.
 */
@Schema(description = "How far back a Discipline's Leaderboard looks, by Run completion time")
public enum Period {
    /** The last twenty-four hours. */
    TODAY("1 day"),

    /** The last seven days. */
    THIS_WEEK("7 days"),

    /** Every Run ever recorded. */
    ALL_TIME(null);

    /** A PostgreSQL interval, or null for no limit. */
    final String interval;

    Period(String interval) {
        this.interval = interval;
    }
}
