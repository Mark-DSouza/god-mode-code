import {
  type Discipline,
  type DisciplineLeaderboard,
  type Leaderboard,
  type Period,
  createApiClient,
} from "@gmc/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";

const api = createApiClient();

/**
 * Where everyone stands on one Passage.
 *
 * Read on the result screen, so it is asked for the moment a Run is recorded —
 * which is also the moment the board it is asking about changed. The backend
 * allows a cache half a minute (its own `Cache-Control`), and this keeps the
 * client's default staleness rather than overriding it: the asker's own new
 * figure is already on the screen, having come back from the request that
 * recorded it, so a board that is thirty seconds behind on somebody else's Run
 * is showing nobody anything wrong.
 *
 * A board that does not load is not an error worth a screen. The result itself
 * arrived and is what the player came for, so the caller renders a quiet line
 * rather than a fault — see `PassageLeaderboard`.
 */
export function usePassageLeaderboard(passageId: string) {
  return useQuery({
    queryKey: ["leaderboard", "passage", passageId],
    queryFn: async (): Promise<Leaderboard> => {
      const result = await api.GET("/api/passages/{passageId}/leaderboard", {
        params: { path: { passageId } },
      });
      if (result.data) return result.data;

      throw new Error(`Could not read the Leaderboard (status ${result.response.status})`);
    },
  });
}

/**
 * Who is best across a whole Discipline, over a period.
 *
 * Keyed by both, so flicking between tabs serves each from the query cache
 * rather than refetching what was read a moment ago.
 */
export function useDisciplineLeaderboard(discipline: Discipline, period: Period) {
  return useQuery({
    queryKey: ["leaderboard", "discipline", discipline, period],
    // The last board stays up while the next loads, so a tab change does not
    // blank the table between two answers.
    placeholderData: keepPreviousData,
    queryFn: async (): Promise<DisciplineLeaderboard> => {
      const result = await api.GET("/api/disciplines/{discipline}/leaderboard", {
        params: { path: { discipline }, query: { period } },
      });
      if (result.data) return result.data;

      throw new Error(`Could not read the Leaderboard (status ${result.response.status})`);
    },
  });
}
