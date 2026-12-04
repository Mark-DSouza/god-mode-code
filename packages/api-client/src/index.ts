import createClient from "openapi-fetch";
import type { components, paths } from "./schema.js";

export type { paths, components } from "./schema.js";

/** The health payload, named so callers do not restate the generated path type. */
export type Health = paths["/api/health"]["get"]["responses"][200]["content"]["application/json"];

/** Anyone who has played, Claimed or otherwise. One shape for both states (ADR-0007). */
export type User = paths["/api/users/me"]["get"]["responses"][200]["content"]["application/json"];

/**
 * The domain's own words, re-exported under them.
 *
 * `components["schemas"]["Passage"]` is the same type, and no screen should have
 * to say that to talk about a Passage. Naming them here is also what keeps the
 * frontend's vocabulary tied to the backend's: rename a schema and every import
 * of it fails to compile rather than quietly meaning something else.
 */
export type Discipline = components["schemas"]["Passage"]["discipline"];
export type Passage = components["schemas"]["Passage"];
export type Challenge = components["schemas"]["Challenge"];
export type TypingRun = components["schemas"]["TypingRun"];
export type TypingRunSubmission = components["schemas"]["TypingRunSubmission"];
export type Rejection = components["schemas"]["Rejection"];
export type RejectionReason = Rejection["reason"];

export type Pattern = components["schemas"]["Pattern"];
export type Family = Pattern["family"];
export type Seniority = Pattern["seniority"];
export type ExampleTest = components["schemas"]["ExampleTest"];
export type SolveChallenge = components["schemas"]["SolveChallenge"];
export type SolveRun = components["schemas"]["SolveRun"];
export type SolveRunSubmission = components["schemas"]["SolveRunSubmission"];
export type Verdict = SolveRun["verdict"];

export type Leaderboard = components["schemas"]["Leaderboard"];
export type LeaderboardEntry = components["schemas"]["LeaderboardEntry"];
export type DisciplineLeaderboard = components["schemas"]["DisciplineLeaderboard"];
export type DisciplineRanking = components["schemas"]["DisciplineRanking"];
export type Period = DisciplineLeaderboard["period"];

export type Profile = components["schemas"]["Profile"];
export type PersonalBest = components["schemas"]["PersonalBest"];
export type HistoryEntry = components["schemas"]["HistoryEntry"];

/**
 * The origin the application is being served from.
 *
 * Read off the page rather than configured. There is no environment variable
 * holding an API host and nothing to point at a different one, because there is
 * no second origin: Caddy serves the built SPA and proxies `/api/*` to Spring
 * Boot behind a single hostname (ADR-0002). A configurable base URL here would
 * be the first step back toward CORS.
 *
 * It has to be absolute rather than a bare `/`: `fetch` in Node — which is what
 * the frontend tests run on — rejects a relative URL outright, so a
 * path-relative client would work in a browser and fail everywhere else.
 */
function currentOrigin(): string {
  return globalThis.location?.origin ?? "http://localhost";
}

/**
 * Resolves `globalThis.fetch` per call rather than capturing it.
 *
 * `createClient` reads `globalThis.fetch` once, at construction. Clients are
 * normally built at module scope, which is evaluated on import — before a test
 * harness has installed its interceptor. The captured reference is then the
 * real `fetch`, and requests escape to the network no matter what the test
 * thought it had stubbed. Delegating on every call keeps the indirection.
 */
const lazyFetch: typeof globalThis.fetch = (...args) => globalThis.fetch(...args);

const CSRF_COOKIE_NAME = "XSRF-TOKEN";
const CSRF_HEADER_NAME = "X-XSRF-TOKEN";
const STATE_CHANGING_METHODS = new Set(["POST", "PUT", "PATCH", "DELETE"]);

/**
 * The double-submit CSRF token the backend hands out as a cookie and expects
 * echoed back as a header on every state-changing request (see
 * `SecurityConfig` on the backend). Read fresh on every call rather than
 * cached: the token is issued lazily, on the first request of a visit, so an
 * early cache could read `null` and never look again.
 */
function csrfTokenFromCookie(): string | null {
  if (typeof document === "undefined") return null;
  const match = document.cookie.match(new RegExp(`(?:^|; )${CSRF_COOKIE_NAME}=([^;]*)`));
  const value = match?.[1];
  return value ? decodeURIComponent(value) : null;
}

export function createApiClient() {
  const client = createClient<paths>({
    baseUrl: currentOrigin(),
    fetch: lazyFetch,
  });

  client.use({
    onRequest({ request }) {
      if (STATE_CHANGING_METHODS.has(request.method)) {
        const token = csrfTokenFromCookie();
        if (token) request.headers.set(CSRF_HEADER_NAME, token);
      }
      return request;
    },
  });

  return client;
}

export type ApiClient = ReturnType<typeof createApiClient>;
