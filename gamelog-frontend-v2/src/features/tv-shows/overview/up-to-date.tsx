import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import type { ReactNode } from "react";
import { LoadError } from "@/components/load-error";
import { Panel } from "@/components/panel";
import { Skeleton } from "@/components/ui/skeleton";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { countdown, daysBetween, formatDate, todayIso } from "@/lib/format";
import { tvByTypeQuery } from "../queries";
import { formatEpisode, seasonOf } from "../tmdb";
import { TVPoster } from "../tv-poster";
import type { TVShowListItem } from "../types";

function byAirDate(a: TVShowListItem, b: TVShowListItem) {
  const dateA = a.nextEpisodeAirDate ?? "9999";
  const dateB = b.nextEpisodeAirDate ?? "9999";
  return dateA.localeCompare(dateB);
}

export function UpToDatePanels() {
  const { data, isPending, isError, refetch } = useQuery(tvByTypeQuery("UP_TO_DATE"));
  const today = todayIso();
  const waiting = data?.content.filter((show) => show.nextEpisode != null) ?? [];
  const newEpisodes = waiting.filter((show) => show.nextEpisodeAired);
  const comingBack = waiting.filter((show) => !show.nextEpisodeAired).sort(byAirDate);

  const body = (content: ReactNode) =>
    isPending ? (
      <Skeleton className="h-48 rounded-xl" />
    ) : isError ? (
      <LoadError onRetry={() => refetch()} />
    ) : (
      content
    );

  return (
    <>
      <Panel title="New episodes" description="Up to date shows with episodes to watch">
        {body(
          newEpisodes.length === 0 ? (
            <Empty>You are up to date. New episodes show up after the next sync.</Empty>
          ) : (
            <ul>
              {newEpisodes.map((show) => (
                <NewEpisodeRow key={show.id} show={show} />
              ))}
            </ul>
          ),
        )}
      </Panel>
      <Panel title="Coming back" description="New seasons of up to date shows">
        {body(
          comingBack.length === 0 ? (
            <Empty>No new seasons announced.</Empty>
          ) : (
            <ul>
              {comingBack.map((show) => (
                <ComingBackRow key={show.id} show={show} today={today} />
              ))}
            </ul>
          ),
        )}
      </Panel>
    </>
  );
}

function Empty({ children }: { children: ReactNode }) {
  return <p className="py-6 text-sm text-muted-foreground">{children}</p>;
}

function ShowRow({
  show,
  detail,
  aside,
}: {
  show: TVShowListItem;
  detail: string;
  aside: ReactNode;
}) {
  const { title } = localizedTitle(show.name, show.originalName, useContentLanguage());

  return (
    <li className="flex items-center gap-3.5 border-t py-2.5 first:border-t-0">
      <TVPoster posterPath={show.posterPath} size="w92" className="w-10 shrink-0 rounded-md" />
      <div className="flex min-w-0 flex-1 flex-col gap-0.5">
        <Link
          to="/tv-shows/library/$showId"
          params={{ showId: show.id }}
          className="truncate text-[14.5px] font-medium hover:underline"
        >
          {title}
        </Link>
        <span className="text-[13px] text-muted-foreground">{detail}</span>
      </div>
      {aside}
    </li>
  );
}

function NewEpisodeRow({ show }: { show: TVShowListItem }) {
  const unwatched = show.airedEpisodes - show.totalWatchedEpisodes;
  return (
    <ShowRow
      show={show}
      detail={`Next ${formatEpisode(show.nextEpisode ?? "")}`}
      aside={
        unwatched > 0 && (
          <span className="shrink-0 rounded-full bg-primary/15 px-2.5 py-1 text-xs font-semibold text-primary">
            {unwatched} new
          </span>
        )
      }
    />
  );
}

function ComingBackRow({ show, today }: { show: TVShowListItem; today: string }) {
  const date = show.nextEpisodeAirDate;
  const code = show.nextEpisode ?? "";
  const label = code.endsWith(":E01") ? `Season ${seasonOf(code)}` : formatEpisode(code);
  const days = date ? daysBetween(today, date) : null;
  return (
    <ShowRow
      show={show}
      detail={`${label} · ${date ? formatDate(date) : "Date TBA"}`}
      aside={
        days != null && (
          <span
            className={cn(
              "shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold",
              days <= 30 ? "bg-primary/15 text-primary" : "bg-muted text-muted-foreground",
            )}
          >
            {countdown(days)}
          </span>
        )
      }
    />
  );
}
