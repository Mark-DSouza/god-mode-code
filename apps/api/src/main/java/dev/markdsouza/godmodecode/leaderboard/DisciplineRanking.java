package dev.markdsouza.godmodecode.leaderboard;

import dev.markdsouza.godmodecode.user.User;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/**
 * One User's Discipline Ranking: the average of their best Run on each distinct
 * Challenge in a Discipline, and where that puts them (CONTEXT.md).
 *
 * @param position   standing among ranked Users, ties sharing a position as on
 *                   a Passage's board. Null when the User has fewer than the
 *                   minimum distinct Challenges — unranked, not ranked badly.
 * @param wpm        the average WPM of their best Run per Challenge.
 * @param accuracy   the average Accuracy of those same Runs.
 * @param challenges how many distinct Challenges those Runs cover, so an
 *                   unranked User can be told how many more they need.
 */
@Schema(description = "A User's average best Run across distinct Challenges in one Discipline")
public record DisciplineRanking(
        @Schema(description = "Standing, with ties sharing a position; null while unranked", example = "3")
                Integer position,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) User user,
        @Schema(description = "Average WPM of the best Run per Challenge", example = "118.4",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                BigDecimal wpm,
        @Schema(description = "Average Accuracy of those same Runs", example = "97.9",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                BigDecimal accuracy,
        @Schema(description = "Distinct Challenges the average covers", example = "7",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                int challenges) {}
