package dev.markdsouza.godmodecode.leaderboard;

import dev.markdsouza.godmodecode.typing.Discipline;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Who is best across a whole Discipline: Users ranked by their Discipline
 * Ranking rather than by any single Run, which would rank whoever found the
 * easiest Passage and ground it.
 *
 * @param entries           the top of the ranking, best first. Only ranked Users.
 * @param you               the requesting User's own row, ranked or not. Null
 *                          when this browser is nobody, or has no Run in this
 *                          Discipline inside the period.
 * @param minimumChallenges distinct Challenges a User needs before they are
 *                          ranked, published so an unranked row can say how far
 *                          off it is.
 */
@Schema(description = "Users ranked by their average best Run across distinct Challenges in one Discipline")
public record DisciplineLeaderboard(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Discipline discipline,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Period period,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DisciplineRanking> entries,
        @Schema(description = "The requesting User's own row, ranked or not") DisciplineRanking you,
        @Schema(description = "Distinct Challenges needed before a User is ranked", example = "5",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                int minimumChallenges) {}
