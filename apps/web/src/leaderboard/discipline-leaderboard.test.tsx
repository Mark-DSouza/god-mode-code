import type { DisciplineLeaderboard, DisciplineRanking } from "@gmc/api-client";
import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import { App } from "../app/App.tsx";
import { returningUser, server } from "../test/msw-server.ts";
import { renderApp } from "../test/render.tsx";

/**
 * A Discipline's Leaderboard, reached the way a player reaches it: from the
 * header, inside the real application, with requests intercepted at the
 * network layer so the URL and its query string are part of what is tested.
 */

function ranking(
  position: number | null,
  handle: string,
  wpm: number,
  challenges = 6,
  mine = false,
): DisciplineRanking {
  return {
    ...(position === null ? {} : { position }),
    user: {
      // Never this browser's id unless the test says so, or a stranger's row
      // would be highlighted as "yours" and prove nothing.
      id: mine ? returningUser.id : crypto.randomUUID(),
      handle,
      claimed: false,
    },
    wpm,
    accuracy: 97,
    challenges,
  };
}

/** Records every request, and answers each with whatever `answer` builds. */
function backendAnswering(answer: (discipline: string, period: string) => DisciplineLeaderboard) {
  const asked: string[] = [];
  server.use(
    http.get("/api/disciplines/:discipline/leaderboard", ({ params, request }) => {
      const period = new URL(request.url).searchParams.get("period") ?? "ALL_TIME";
      asked.push(`${String(params.discipline)} ${period}`);
      return HttpResponse.json(answer(String(params.discipline), period));
    }),
  );
  return asked;
}

function board(
  entries: DisciplineRanking[],
  you: DisciplineRanking | null = null,
  discipline: "QUOTES" | "PROSE" = "QUOTES",
): DisciplineLeaderboard {
  return {
    discipline,
    period: "ALL_TIME",
    entries,
    minimumChallenges: 5,
    ...(you ? { you } : {}),
  };
}

async function openLeaderboard() {
  renderApp(<App />);
  await userEvent.click(await screen.findByRole("button", { name: /^leaderboard$/i }));
  return screen.findByRole("table");
}

describe("a Discipline's Leaderboard", () => {
  it("is reached from the header and ranks Users by their Discipline Ranking", async () => {
    backendAnswering(() =>
      board([ranking(1, "FAST_OTTER", 131.4), ranking(2, "STEADY_HERON", 118)]),
    );

    const table = await openLeaderboard();

    const rows = within(table).getAllByRole("row").slice(1);
    expect(rows[0]).toHaveTextContent("FAST_OTTER");
    expect(rows[0]).toHaveTextContent("131");
    expect(rows[1]).toHaveTextContent("STEADY_HERON");
  });

  it("asks for the Discipline and period chosen, and offers no per-Challenge choice", async () => {
    const asked = backendAnswering((discipline) =>
      board([ranking(1, discipline === "PROSE" ? "PROSE_OWL" : "QUOTE_OWL", 100)]),
    );

    await openLeaderboard();
    expect(asked).toContain("QUOTES ALL_TIME");

    await userEvent.selectOptions(screen.getByRole("combobox", { name: /discipline/i }), "PROSE");
    expect(await screen.findByText("PROSE_OWL")).toBeInTheDocument();

    await userEvent.click(screen.getByRole("tab", { name: /today/i }));
    await screen.findByRole("tab", { name: /today/i, selected: true });
    expect(asked).toContain("PROSE TODAY");

    await userEvent.click(screen.getByRole("tab", { name: /this week/i }));
    expect(asked).toContain("PROSE THIS_WEEK");

    // Code is ranked by solve duration, never alongside a WPM, and a single
    // Challenge's board lives on the result screen.
    const options = within(screen.getByRole("combobox", { name: /discipline/i }))
      .getAllByRole("option")
      .map((option) => option.textContent);
    expect(options).toEqual(["Quotes", "Prose"]);
    expect(screen.getAllByRole("combobox")).toHaveLength(1);
  });

  it("highlights the asker's own row when they are ranked", async () => {
    const mine = ranking(2, returningUser.handle, 120, 7, true);
    backendAnswering(() => board([ranking(1, "FAST_OTTER", 140), mine], mine));

    await openLeaderboard();

    const row = within(screen.getByRole("table")).getByText(returningUser.handle).closest("tr");
    expect(row).toHaveTextContent(/you/i);
    expect(screen.getByText("FAST_OTTER").closest("tr")).not.toHaveTextContent(/you/i);
  });

  it("pins an unranked asker's row and says how many more Challenges they need", async () => {
    const mine = ranking(null, returningUser.handle, 150, 3, true);
    backendAnswering(() => board([ranking(1, "FAST_OTTER", 140)], mine));

    await openLeaderboard();

    const row = within(screen.getByRole("table")).getByText(returningUser.handle).closest("tr");
    expect(row).toHaveTextContent(/you/i);
    expect(row).toHaveTextContent("—");
    expect(screen.getByText(/2 more distinct quotes passages to be ranked/i)).toBeInTheDocument();
  });

  it("tells somebody with no Runs in the period what it takes to be ranked", async () => {
    backendAnswering(() => board([]));

    renderApp(<App />);
    await userEvent.click(await screen.findByRole("button", { name: /^leaderboard$/i }));

    expect(await screen.findByText(/nobody is ranked/i)).toBeInTheDocument();
    expect(screen.getByText(/type 5 distinct quotes passages to be ranked/i)).toBeInTheDocument();
  });

  it("says so quietly when the board cannot be read", async () => {
    server.use(
      http.get(
        "/api/disciplines/:discipline/leaderboard",
        () => new HttpResponse(null, { status: 500 }),
      ),
    );

    renderApp(<App />);
    await userEvent.click(await screen.findByRole("button", { name: /^leaderboard$/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent(/could not read/i);
  });
});
