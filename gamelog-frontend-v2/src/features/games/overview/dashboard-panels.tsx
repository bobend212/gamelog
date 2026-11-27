import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { useState } from "react";
import type { components } from "@/api/schema";
import { LoadError } from "@/components/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { timeAgo } from "@/lib/format";
import { GameCover } from "../game-cover";
import { gamesDashboardQuery } from "../queries";
import { StatusBadge } from "../status-badge";
import { Panel } from "./wishlist-releases";

const number = new Intl.NumberFormat("en-GB");

export function GamesAndHours() {
  const { data, isPending, isError, refetch } = useQuery(gamesDashboardQuery);
  const [metric, setMetric] = useState<"games" | "hours">("games");

  return (
    <Panel title="Games and hours" description="Play time in your library and completions per year">
      {isPending ? (
        <Skeleton className="h-72 rounded-xl" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <div className="flex flex-col gap-5">
          <dl className="grid grid-cols-1 gap-px overflow-hidden rounded-xl border bg-border sm:grid-cols-3">
            <Total label="Played in total" value={`${number.format(data.playTime.totalHours)} h`} />
            <Total
              label="Completed"
              dot="bg-status-completed"
              value={`${number.format(data.stats.completed)} games`}
              detail={`${number.format(data.playTime.completedHours)} h`}
            />
            <Total
              label="Dropped"
              dot="bg-status-dropped"
              value={`${number.format(data.stats.dropped)} games`}
              detail={`${number.format(data.playTime.droppedHours)} h`}
            />
          </dl>
          <div className="flex flex-col gap-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h3 className="text-sm font-semibold">Completed per year</h3>
              <fieldset
                aria-label="Chart shows"
                className="flex min-w-0 gap-1 rounded-lg border p-1"
              >
                {(["games", "hours"] as const).map((option) => (
                  <button
                    key={option}
                    type="button"
                    aria-pressed={metric === option}
                    onClick={() => setMetric(option)}
                    className={cn(
                      "min-h-8 cursor-pointer rounded-md px-3 text-[13px] font-medium capitalize outline-ring focus-visible:outline-2 pointer-coarse:min-h-10",
                      metric === option
                        ? "bg-accent text-foreground"
                        : "text-muted-foreground hover:text-foreground",
                    )}
                  >
                    {option}
                  </button>
                ))}
              </fieldset>
            </div>
            <CompletionsChart years={data.yearlyCompletions} metric={metric} />
          </div>
        </div>
      )}
    </Panel>
  );
}

function Total({
  label,
  value,
  detail,
  dot,
}: {
  label: string;
  value: string;
  detail?: string;
  dot?: string;
}) {
  return (
    <div className="flex flex-col gap-1 bg-card px-4 py-3">
      <dt className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
        {dot && <span className={cn("size-2 shrink-0 rounded-full", dot)} aria-hidden />}
        {label}
      </dt>
      <dd className="flex flex-wrap items-baseline gap-x-2">
        <span className="text-xl font-semibold tracking-tight tabular-nums">{value}</span>
        {detail && <span className="text-sm text-muted-foreground tabular-nums">{detail}</span>}
      </dd>
    </div>
  );
}

function CompletionsChart({
  years,
  metric,
}: {
  years: components["schemas"]["YearCompletionStat"][];
  metric: "games" | "hours";
}) {
  const shown = [...years].sort((a, b) => a.year - b.year).slice(-8);
  const value = (y: (typeof shown)[number]) => (metric === "games" ? y.count : y.hours);
  const max = Math.max(1, ...shown.map(value));
  const currentYear = new Date().getFullYear();

  if (shown.length === 0) {
    return (
      <p className="py-6 text-sm text-muted-foreground">No completed games with a date yet.</p>
    );
  }

  return (
    <div
      role="img"
      aria-label={shown.map((y) => `${y.year}: ${y.count} games, ${y.hours} h`).join("; ")}
      className="flex h-52 items-end gap-2"
    >
      {shown.map((y) => (
        <div
          key={y.year}
          className="flex h-full min-w-0 flex-1 flex-col items-center justify-end gap-1.5"
        >
          <span className="text-xs font-semibold tabular-nums">
            {metric === "games" ? y.count : `${number.format(y.hours)}`}
          </span>
          <span
            className={cn(
              "w-full max-w-10 rounded-t-md transition-[height] duration-300",
              y.year === currentYear ? "bg-primary" : "bg-muted-foreground/35",
            )}
            style={{ height: `${Math.max(3, (value(y) / max) * 75)}%` }}
          />
          <span className="text-xs text-muted-foreground tabular-nums">{y.year}</span>
        </div>
      ))}
    </div>
  );
}

export function RecentlyUpdated() {
  const { data, isPending, isError, refetch } = useQuery(gamesDashboardQuery);

  return (
    <Panel title="Recently updated" description="Your latest changes">
      {isPending ? (
        <Skeleton className="h-48 rounded-xl" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <ul>
          {data.recentlyUpdated.slice(0, 6).map((game) => (
            <li
              key={game.id}
              className="flex items-center gap-3.5 border-t py-2.5 first:border-t-0"
            >
              <GameCover game={game} className="w-9 shrink-0 rounded-md" />
              <Link
                to="/games/library/$gameId"
                params={{ gameId: game.id }}
                className="min-w-0 flex-1 truncate text-[14.5px] font-medium hover:underline"
              >
                {game.title}
              </Link>
              <StatusBadge status={game.status} className="shrink-0" />
              <span className="hidden w-24 shrink-0 text-right text-[13px] text-muted-foreground sm:block">
                {timeAgo(game.updatedAt)}
              </span>
            </li>
          ))}
        </ul>
      )}
    </Panel>
  );
}
