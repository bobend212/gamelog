import { useQuery } from "@tanstack/react-query";
import { cn } from "cn";
import { Check, ChevronDown, ChevronLeft, ChevronRight, ImageOff } from "lucide-react";
import { type ReactNode, useState } from "react";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useContentLanguage } from "@/lib/content-language";
import { formatDate, todayIso } from "@/lib/format";
import { tmdbImage } from "@/lib/tmdb";
import { seasonEpisodesQuery } from "./queries";
import type { Episode, Season } from "./types";

const pad = (n: number) => String(n).padStart(2, "0");

function airInfo(airDate: string | null, today: string) {
  if (airDate == null) return { aired: false, label: "Air date TBA" };
  if (airDate > today) return { aired: false, label: `Airs ${formatDate(airDate)}` };
  return { aired: true, label: formatDate(airDate) };
}

export function EpisodeList({
  showId,
  season,
  onWatched,
}: {
  showId: number;
  season: Season;
  onWatched: (count: number) => void;
}) {
  const { data, isPending, isError, refetch } = useQuery(
    seasonEpisodesQuery(showId, season.seasonNumber, useContentLanguage()),
  );
  const [openNumber, setOpenNumber] = useState<number | null>(null);

  if (isPending) {
    return (
      <div className="flex flex-col gap-2 border-t p-4">
        <Skeleton className="h-10 rounded-lg" />
        <Skeleton className="h-10 rounded-lg" />
        <Skeleton className="h-10 rounded-lg" />
      </div>
    );
  }

  if (isError) {
    return (
      <div
        role="alert"
        className="flex flex-wrap items-center justify-between gap-3 border-t p-4 text-sm"
      >
        <span className="text-muted-foreground">Could not load episodes from TMDB.</span>
        <Button variant="outline" onClick={() => refetch()}>
          Try again
        </Button>
      </div>
    );
  }

  const today = todayIso();
  return (
    <ol aria-label={`${season.name} episodes`}>
      {data.map((episode, i) => {
        const prev = data[i - 1];
        const next = data[i + 1];
        return (
          <EpisodeRow
            key={episode.episodeNumber}
            episode={episode}
            season={season}
            today={today}
            open={openNumber === episode.episodeNumber}
            onToggle={() =>
              setOpenNumber(openNumber === episode.episodeNumber ? null : episode.episodeNumber)
            }
            onPrev={prev ? () => setOpenNumber(prev.episodeNumber) : undefined}
            onNext={next ? () => setOpenNumber(next.episodeNumber) : undefined}
            onWatched={onWatched}
          />
        );
      })}
    </ol>
  );
}

function EpisodeRow({
  episode,
  season,
  today,
  open,
  onToggle,
  onPrev,
  onNext,
  onWatched,
}: {
  episode: Episode;
  season: Season;
  today: string;
  open: boolean;
  onToggle: () => void;
  onPrev?: () => void;
  onNext?: () => void;
  onWatched: (count: number) => void;
}) {
  const n = episode.episodeNumber;
  const code = `E${pad(n)}`;
  const { aired, label } = airInfo(episode.airDate, today);
  const markable = aired && n <= season.episodeCount;
  const watched = n <= season.watchedCount;
  const isNext = aired && n === season.watchedCount + 1;
  const toggleWatched = () => onWatched(watched ? n - 1 : n);
  const runtime = episode.runtime ? `${episode.runtime}` : null;
  const meta = aired ? [label, runtime && `${runtime}m`].filter(Boolean).join(" · ") : label;
  const details = aired
    ? [
        `Aired ${label}`,
        runtime && `${runtime} min`,
        episode.voteAverage > 0 && `TMDB ${episode.voteAverage.toFixed(1)}`,
      ]
        .filter(Boolean)
        .join(" · ")
    : label;
  const checkLabel = !markable
    ? `${code} has not aired yet`
    : watched
      ? `Unmark ${code} and later episodes`
      : `Mark watched up to ${code}`;
  const actionLabel = !markable
    ? "Not aired yet"
    : watched
      ? n === season.watchedCount
        ? "Mark as unwatched"
        : "Mark unwatched from here"
      : isNext
        ? "Mark watched"
        : `Mark watched up to ${code}`;

  return (
    <li className={cn("border-t", open && "bg-muted/30")}>
      <div className="flex items-center gap-1 py-1 pr-3 pl-2">
        <button
          type="button"
          aria-label={checkLabel}
          disabled={!markable}
          onClick={toggleWatched}
          className="flex size-11 shrink-0 cursor-pointer items-center justify-center rounded-full outline-ring focus-visible:outline-2 disabled:cursor-default"
        >
          <span
            aria-hidden
            className={cn(
              "flex size-[22px] items-center justify-center rounded-full border-[1.5px]",
              watched
                ? "border-primary bg-primary text-primary-foreground"
                : markable
                  ? "border-muted-foreground/60"
                  : "border-dashed border-muted-foreground/35",
            )}
          >
            {watched && <Check className="size-3.5" strokeWidth={3} />}
          </span>
        </button>
        <button
          type="button"
          aria-expanded={open}
          onClick={onToggle}
          className="flex min-h-13 min-w-0 flex-1 cursor-pointer items-center gap-3 rounded-lg px-1 py-1.5 text-left outline-ring focus-visible:outline-2"
        >
          <span className="w-8 shrink-0 text-xs text-muted-foreground tabular-nums">{code}</span>
          <span className="flex min-w-0 flex-1 flex-col gap-0.5">
            <span className="flex min-w-0 items-center gap-2">
              <span
                className={cn("truncate text-sm font-medium", !aired && "text-muted-foreground")}
              >
                {episode.name}
              </span>
              {isNext && (
                <Tag className="border-primary/50 bg-primary/15 text-status-playing">Next</Tag>
              )}
              {episode.episodeType === "finale" && (
                <Tag className="border-status-on-hold/50 bg-status-on-hold/10 text-status-on-hold">
                  Finale
                </Tag>
              )}
            </span>
            <span className="text-xs text-muted-foreground">{meta}</span>
          </span>
          <ChevronDown
            aria-hidden
            className={cn(
              "size-4 shrink-0 text-muted-foreground transition-transform",
              open && "rotate-180",
            )}
          />
        </button>
      </div>
      {open && (
        <div className="flex flex-wrap gap-x-5 gap-y-4 px-4 pt-1 pb-5 md:pl-26">
          {episode.stillPath ? (
            <img
              src={tmdbImage(episode.stillPath, "w300")}
              alt=""
              className="aspect-video w-full max-w-75 shrink-0 rounded-lg border object-cover"
            />
          ) : (
            <div className="flex aspect-video w-full max-w-75 shrink-0 items-center justify-center gap-1.5 rounded-lg border bg-muted text-xs text-muted-foreground">
              <ImageOff className="size-4" aria-hidden />
              No still yet
            </div>
          )}
          <div className="flex min-w-0 flex-[999_1_20rem] flex-col gap-2.5">
            <p className="text-[13px] text-muted-foreground">{details}</p>
            {episode.overview ? (
              <p className="max-w-prose text-sm leading-relaxed text-foreground/90">
                {episode.overview}
              </p>
            ) : (
              <p className="text-sm text-muted-foreground italic">No description yet.</p>
            )}
            <div className="mt-0.5 flex flex-wrap items-center gap-2">
              <Button
                variant={watched || !markable ? "outline" : "default"}
                size="lg"
                className="h-10"
                disabled={!markable}
                onClick={toggleWatched}
              >
                {actionLabel}
              </Button>
              <Button
                variant="outline"
                size="icon-lg"
                className="size-10"
                aria-label="Previous episode"
                disabled={!onPrev}
                onClick={onPrev}
              >
                <ChevronLeft aria-hidden />
              </Button>
              <Button
                variant="outline"
                size="icon-lg"
                className="size-10"
                aria-label="Next episode"
                disabled={!onNext}
                onClick={onNext}
              >
                <ChevronRight aria-hidden />
              </Button>
            </div>
          </div>
        </div>
      )}
    </li>
  );
}

function Tag({ className, children }: { className: string; children: ReactNode }) {
  return (
    <span
      className={cn(
        "shrink-0 rounded-full border px-1.5 text-[11px] leading-[18px] font-semibold",
        className,
      )}
    >
      {children}
    </span>
  );
}
