import { createApiClient } from "@gmc/api-client";

const api = createApiClient();

/**
 * Gives up a Challenge without finishing it, so the Passage or Pattern just read
 * cannot be rehearsed and answered later (ADR-0003).
 *
 * Fire and forget: the player is leaving either way, and if this never arrives
 * the Issue simply expires, or is abandoned by the next Challenge they ask for.
 */
export function abandonChallenge(issueId: string): void {
  api.DELETE("/api/issues/{issueId}", { params: { path: { issueId } } }).catch(() => undefined);
}
