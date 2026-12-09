import type { SolveRun } from "@gmc/api-client";
import { SignInPrompt } from "../auth/SignInPrompt.tsx";
import { Badge, Button, Card, SolveResultPanel } from "../design-system/index.ts";
import { PersonalBestCallout } from "../profile/PersonalBestCallout.tsx";

/**
 * What the Solve Run was worth.
 *
 * A different screen from the Typing Run's result, not a variant of it. The
 * Verdict is the hero because the Verdict is the result; tests, duration and
 * WPM sit beneath it as a three-up. Accuracy and errors are not here and are not
 * blank either — a Solve Run has no target text to be accurate against, and
 * rendering an empty cell where a Typing Run has a number would be inventing a
 * measurement (ADR-0006).
 */
export function SolveResultScreen({
  run,
  onSolveAgain,
  onPickAnother,
  onSignIn,
  pending,
  failed,
}: {
  run: SolveRun;
  onSolveAgain: () => void;
  onPickAnother: () => void;
  onSignIn: () => void;
  /** Whether the next Challenge is on its way, so "Try again" is not a dead button. */
  pending: boolean;
  failed: boolean;
}) {
  return (
    <section className="flex flex-col items-center gap-6" aria-label="Solve Run result">
      <Badge tone="warning" dot={run.personalBest}>
        {run.personalBest ? "New Personal Best" : "Solve Run logged"}
      </Badge>

      <SolveResultPanel
        className="w-full"
        verdict={run.verdict}
        testsPassed={run.testsPassed}
        testsTotal={run.testsTotal}
        // Whole seconds. A tenth of a second is below the resolution of what is
        // being measured, which is somebody thinking.
        time={Math.round(run.elapsedMillis / 1000)}
        wpm={Number(run.wpm)}
      />

      <Feedback run={run} />

      {/* Only a Passed Solve Run ever gets here: a program that does not work is
          not a best at anything, and the server is the one that decides it. */}
      {run.personalBest && (
        <PersonalBestCallout
          wpm={run.wpm}
          previousBestWpm={run.previousBestWpm}
          discipline="CODE"
        />
      )}

      <div className="flex flex-wrap justify-center gap-4">
        <Button size="lg" disabled={pending} onClick={onSolveAgain}>
          {pending ? "Dealing you a Pattern" : "Try this Pattern again"}
        </Button>
        <Button size="lg" variant="secondary" onClick={onPickAnother}>
          Pick another Pattern
        </Button>
      </div>

      {failed && (
        <Card role="alert" className="max-w-[48ch] text-center">
          <p className="font-body text-sm text-error">
            Could not get that Pattern again. The backend did not answer — try again.
          </p>
        </Card>
      )}

      <p className="font-code text-xs text-disabled">
        Code · judged by executing your code against the tests
      </p>

      {/* Last, not first: the invitation to sign in follows a Run worth
          keeping rather than fighting the result for attention (ADR-0011). */}
      <SignInPrompt onSignIn={onSignIn} />
    </section>
  );
}

/**
 * Why it did not pass, under the rule competitive programming converged on.
 *
 * An Example Test's failure is quoted in full — the player saw that case before
 * they started, so nothing leaks. A Hidden Test's failure is a number and
 * nothing else (CONTEXT.md). The server has already applied that rule; this
 * only says it in sentences, and says the one thing a count alone does not:
 * every example passing and hidden tests failing means the approach is right
 * and the edge cases are not.
 */
function Feedback({ run }: { run: SolveRun }) {
  const { exampleTestFailures, hiddenTestsFailed, hiddenTestsTotal, fault } = run.feedback;

  if (run.verdict === "error" && fault) {
    return (
      <p className="font-code text-sm text-warning">Raised {fault} before any test could run.</p>
    );
  }
  if (run.verdict !== "failed") return null;

  const hidden = `${hiddenTestsFailed} of ${hiddenTestsTotal} Hidden Tests`;

  return (
    <Card role="region" aria-label="What failed" className="flex w-full flex-col gap-3">
      {exampleTestFailures.length === 0 ? (
        <p className="font-body text-sm text-body">
          You passed every Example Test and failed {hidden}. Your approach holds — look at the edge
          cases.
        </p>
      ) : (
        <>
          <ul className="flex flex-col gap-3">
            {exampleTestFailures.map((failure) => (
              <li key={failure.name} className="flex flex-col gap-1">
                <span className="font-body text-xs text-muted">{failure.name}</span>
                <code className="font-code text-sm text-body">
                  <span>{failure.call}</span> <span className="text-accent">→</span>{" "}
                  <span>{failure.expected}</span>
                </code>
                <code className="font-code text-xs whitespace-pre-wrap text-error">
                  {failure.detail}
                </code>
              </li>
            ))}
          </ul>
          {hiddenTestsFailed > 0 && (
            <p className="font-body text-sm text-muted">{hidden} failed as well.</p>
          )}
        </>
      )}
    </Card>
  );
}
