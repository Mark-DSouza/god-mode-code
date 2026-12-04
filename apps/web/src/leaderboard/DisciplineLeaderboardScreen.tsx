import type { Discipline, DisciplineRanking, Period } from "@gmc/api-client";
import { useState } from "react";
import { useDisciplineLeaderboard } from "../api/leaderboard.ts";
import { initialsFor } from "../app/initials.ts";
import {
  Avatar,
  Button,
  Card,
  Select,
  Table,
  type TableColumn,
  Tabs,
} from "../design-system/index.ts";
import { DISCIPLINES } from "../run/disciplines.ts";

/**
 * The Disciplines ranked by WPM. Code is ranked by solve duration, which is not
 * comparable with a WPM and is not ranked on this board.
 */
const RANKED = ["QUOTES", "PROSE"] as const satisfies readonly Discipline[];

const PERIODS: { id: Period; label: string }[] = [
  { id: "TODAY", label: "Today" },
  { id: "THIS_WEEK", label: "This Week" },
  { id: "ALL_TIME", label: "All Time" },
];

interface Row {
  ranking: DisciplineRanking;
  mine: boolean;
}

const COLUMNS: TableColumn<Row>[] = [
  {
    key: "position",
    label: "#",
    width: "56px",
    align: "center",
    // A dash for an unranked asker: they have a standing but no place yet.
    render: (_value, row) => row.ranking.position ?? "—",
  },
  {
    key: "user",
    label: "User",
    render: (_value, row) => (
      <span className="flex min-w-0 items-center gap-3">
        <Avatar initials={initialsFor(row.ranking.user.handle)} size={26} glow={false} />
        <span className="truncate">{row.ranking.user.handle}</span>
        {/* Not colour alone, as on a Passage's board (ADR-0010). */}
        {row.mine && (
          <span className="shrink-0 font-display text-2xs tracking-wider text-rain-bright uppercase">
            you
          </span>
        )}
      </span>
    ),
  },
  {
    key: "wpm",
    label: "WPM",
    width: "84px",
    align: "right",
    render: (_value, row) => Math.round(row.ranking.wpm),
  },
  {
    key: "accuracy",
    label: "Acc",
    width: "84px",
    align: "right",
    muted: true,
    render: (_value, row) => `${row.ranking.accuracy.toFixed(1)}%`,
  },
  {
    key: "challenges",
    label: "Passages",
    width: "96px",
    align: "right",
    muted: true,
    render: (_value, row) => row.ranking.challenges,
  },
];

/**
 * Who is best across a whole Discipline: each User's average best Run over at
 * least five distinct Passages, never their single best.
 *
 * A Discipline selector and a period, and deliberately no per-Passage choice —
 * a single Passage's board is on the result screen, where that Passage is in
 * hand.
 */
export function DisciplineLeaderboardScreen({ onLeave }: { onLeave: () => void }) {
  const [discipline, setDiscipline] = useState<(typeof RANKED)[number]>("QUOTES");
  const [period, setPeriod] = useState<Period>("ALL_TIME");
  const board = useDisciplineLeaderboard(discipline, period);
  const title = DISCIPLINES[discipline].title;

  return (
    <section className="flex w-full flex-col gap-5" aria-label="Leaderboard">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="font-display text-2xl tracking-wide text-heading uppercase [text-shadow:var(--glow-sm)]">
          Leaderboard
        </h1>
        <Select
          label="Discipline"
          value={discipline}
          options={RANKED.map((value) => ({ value, label: DISCIPLINES[value].title }))}
          onChange={(value) => setDiscipline(value as (typeof RANKED)[number])}
        />
      </div>

      <Tabs
        label="Leaderboard period"
        items={PERIODS}
        value={period}
        onChange={(id) => setPeriod(id as Period)}
      />

      {board.isPending && (
        <p role="status" className="font-display text-sm tracking-wide text-muted uppercase">
          Reading the Leaderboard
        </p>
      )}

      {board.isError && (
        <Card role="alert" className="text-center">
          <p className="font-body text-sm text-error">
            Could not read the Leaderboard. The backend did not answer — try again.
          </p>
        </Card>
      )}

      {board.data && (
        <Ranking
          entries={board.data.entries}
          you={board.data.you}
          minimum={board.data.minimumChallenges}
          title={title}
        />
      )}

      <div className="flex justify-center">
        <Button variant="ghost" onClick={onLeave}>
          Back
        </Button>
      </div>
    </section>
  );
}

function Ranking({
  entries,
  you,
  minimum,
  title,
}: {
  entries: DisciplineRanking[];
  you: DisciplineRanking | undefined;
  minimum: number;
  title: string;
}) {
  const rows: Row[] = entries.map((ranking) => ({
    ranking,
    mine: ranking.user.id === you?.user.id,
  }));
  // Pinned from below, or from unranked: the asker always sees where they stand.
  if (you && !rows.some((row) => row.mine)) {
    rows.push({ ranking: you, mine: true });
  }

  const needed = you ? minimum - you.challenges : minimum;

  return (
    <>
      {entries.length === 0 && (
        <p className="font-body text-sm text-muted">
          Nobody is ranked in {title} for this period yet.
        </p>
      )}

      {rows.length > 0 && (
        <Table
          columns={COLUMNS}
          rows={rows}
          getRowKey={(row) => row.ranking.user.id}
          getHighlight={(row) => row.mine}
          label={`${title} Leaderboard`}
        />
      )}

      {needed > 0 && (
        <p className="font-code text-xs text-disabled">
          {you
            ? `${needed} more distinct ${title} ${needed === 1 ? "Passage" : "Passages"} to be ranked.`
            : `Type ${minimum} distinct ${title} Passages to be ranked.`}
        </p>
      )}
    </>
  );
}
