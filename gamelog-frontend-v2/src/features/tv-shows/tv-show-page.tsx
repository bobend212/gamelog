import { useQuery } from "@tanstack/react-query";
import { Link, useNavigate } from "@tanstack/react-router";
import { cn } from "cn";
import { ChevronDown, ChevronLeft, Minus, Plus, Star, Trash2 } from "lucide-react";
import { useId, useState } from "react";
import { BackdropGallery } from "@/components/backdrop-gallery";
import { Page } from "@/components/layout/page";
import { LoadError } from "@/components/load-error";
import { ProgressBar } from "@/components/progress-bar";
import { RatingInput } from "@/components/rating-input";
import { TrailerButton } from "@/components/trailer-button";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { formatDate } from "@/lib/format";
import { tmdbImage } from "@/lib/tmdb";
import { EpisodeList } from "./episode-list";
import { useRemoveTVShow, useShowEditor } from "./mutations";
import { seasonEpisodesQuery, tvShowDetailsQuery, tvShowQuery } from "./queries";
import { trackingMeta, trackingTypes } from "./tracking";
import { TrackingBadge, TVPoster } from "./tv-poster";
import type { Season, TVShow } from "./types";

export function TVShowPage({ id }: { id: number }) {
  const { data, isPending, isError, refetch } = useQuery(tvShowQuery(id));

  return (
    <Page>
      <Link
        to="/tv-shows/library"
        className="-mb-4 inline-flex min-h-9 items-center gap-1 self-start text-sm font-medium text-muted-foreground hover:text-foreground"
      >
        <ChevronLeft className="size-4" aria-hidden />
        TV shows
      </Link>
      {isPending ? (
        <div className="flex flex-col gap-6">
          <Skeleton className="h-64 rounded-2xl" />
          <Skeleton className="h-40 rounded-2xl" />
        </div>
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <ShowContent show={data} />
      )}
    </Page>
  );
}

const pad = (n: number) => String(n).padStart(2, "0");

function summarize(seasons: Season[]) {
  const watched = seasons.reduce((sum, s) => sum + s.watchedCount, 0);
  const episodes = seasons.reduce((sum, s) => sum + s.episodeCount, 0);
  const aired = seasons.reduce((sum, s) => sum + s.airedEpisodeCount, 0);
  const next = seasons.find((s) => s.watchedCount < s.episodeCount);
  const rated = seasons.filter((s) => s.rating != null);
  const rating = rated.length
    ? Math.round((rated.reduce((sum, s) => sum + (s.rating ?? 0), 0) / rated.length) * 10) / 10
    : null;
  return {
    watched,
    episodes,
    aired,
    rating,
    nextEpisode: next ? `S${pad(next.seasonNumber)}E${pad(next.watchedCount + 1)}` : null,
    nextAired: next != null && next.watchedCount < next.airedEpisodeCount,
    nextSeason: next?.seasonNumber ?? null,
    nextNumber: next ? next.watchedCount + 1 : null,
  };
}

function ShowContent({ show }: { show: TVShow }) {
  const editor = useShowEditor(show.id);
  const removeShow = useRemoveTVShow();
  const navigate = useNavigate();
  const statusId = useId();
  const overviewId = useId();
  const seasons = [...show.seasons].sort((a, b) => a.seasonNumber - b.seasonNumber);
  const summary = summarize(seasons);
  const language = useContentLanguage();
  const { title, subtitle } = localizedTitle(show.name, show.originalName, language);
  const { data: details } = useQuery(tvShowDetailsQuery(show.id, language));
  const { data: nextSeasonEpisodes } = useQuery({
    ...seasonEpisodesQuery(show.id, summary.nextSeason ?? 0, language),
    enabled: summary.nextSeason != null,
  });
  const nextTitle = nextSeasonEpisodes?.find((e) => e.episodeNumber === summary.nextNumber)?.name;
  const years = [show.firstAirDate, show.lastAirDate]
    .map((date) => date?.slice(0, 4))
    .filter((year, i, all): year is string => !!year && all.indexOf(year) === i)
    .join("-");
  const providers = show.vodProviders;

  const remove = async () => {
    await navigate({ to: "/tv-shows/library" });
    removeShow(show);
  };

  return (
    <>
      <header className="flex flex-wrap gap-6">
        <TVPoster
          posterPath={show.posterPath}
          size="w500"
          className="w-32 shrink-0 rounded-xl md:w-48"
        />
        <div className="flex min-w-0 flex-1 basis-72 flex-col gap-3">
          <div className="flex flex-wrap items-center gap-2.5">
            <TrackingBadge
              label={trackingMeta[show.trackingType].label}
              chip={trackingMeta[show.trackingType].chip}
            />
            {summary.rating != null && (
              <span className="inline-flex items-center gap-1 text-sm font-semibold text-rating">
                <Star className="size-4 fill-rating" aria-hidden />
                {summary.rating.toFixed(1)}
                <span className="font-normal text-muted-foreground">/ 10</span>
              </span>
            )}
          </div>
          <div>
            <h1 className="text-3xl font-semibold tracking-tight md:text-4xl">{title}</h1>
            {subtitle && <p className="mt-1 text-lg text-muted-foreground">{subtitle}</p>}
          </div>
          <p className="text-sm text-muted-foreground">
            {[years, show.status, `${seasons.length || show.numberOfSeasons} seasons`]
              .filter(Boolean)
              .join(" · ")}
          </p>
          {providers.length > 0 && (
            <ul aria-label="Where to watch" className="flex flex-wrap gap-2">
              {providers.map((provider) => (
                <li key={provider.id}>
                  {provider.logoPath && (
                    <img
                      src={tmdbImage(provider.logoPath, "w92")}
                      alt={provider.name}
                      title={provider.name}
                      className="size-9 rounded-lg"
                    />
                  )}
                </li>
              ))}
            </ul>
          )}
          {details?.trailerKey && (
            <div>
              <TrailerButton videoKey={details.trailerKey} title={title} />
            </div>
          )}
          {seasons.length > 0 && (
            <div className="mt-1 flex max-w-xl flex-col gap-2 rounded-2xl border bg-card p-4">
              <div className="flex flex-wrap items-baseline justify-between gap-2 text-sm">
                <span className="font-medium">
                  {summary.watched} of {summary.episodes} episodes
                  {summary.aired < summary.episodes && ` · ${summary.aired} aired`}
                </span>
                <span className="text-muted-foreground">
                  {summary.nextEpisode
                    ? `Next: ${summary.nextEpisode}${nextTitle ? ` · ${nextTitle}` : ""}${summary.nextAired ? "" : " (not aired yet)"}`
                    : "All watched"}
                </span>
              </div>
              <ProgressBar
                value={summary.watched}
                max={summary.episodes}
                label="Show progress"
                className="h-2"
              />
            </div>
          )}
        </div>
      </header>

      {details?.overview && (
        <section aria-labelledby={overviewId} className="flex flex-col gap-3">
          <h2 id={overviewId} className="text-xl font-semibold tracking-tight">
            Overview
          </h2>
          <p className="max-w-3xl text-[15px] leading-relaxed text-muted-foreground">
            {details.overview}
          </p>
        </section>
      )}

      <section aria-labelledby={statusId} className="flex flex-col gap-3">
        <h2 id={statusId} className="text-xl font-semibold tracking-tight">
          Status
        </h2>
        <fieldset
          aria-labelledby={statusId}
          className="grid min-w-0 grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-6"
        >
          {trackingTypes.map((t) => {
            const active = show.trackingType === t.type;
            return (
              <button
                key={t.type}
                type="button"
                aria-pressed={active}
                onClick={() => !active && editor.setTracking(t.type)}
                className={cn(
                  "flex min-h-11 cursor-pointer items-center justify-center gap-1.5 rounded-lg border px-2 text-[13px] font-semibold outline-ring transition-colors focus-visible:outline-2",
                  active ? t.chip : "text-muted-foreground hover:border-muted-foreground/50",
                )}
              >
                <span className={cn("size-1.5 rounded-full", t.dot)} aria-hidden />
                {t.label}
              </button>
            );
          })}
        </fieldset>
        {show.trackingType !== "COMPLETED" && seasons.length > 0 && (
          <p className="text-[13px] text-muted-foreground">
            Setting Completed marks every episode as watched.
          </p>
        )}
      </section>

      <section aria-labelledby="seasons-title" className="flex flex-col gap-3">
        <h2 id="seasons-title" className="text-xl font-semibold tracking-tight">
          Seasons
        </h2>
        {seasons.length === 0 ? (
          <p className="rounded-2xl border border-dashed p-5 text-sm text-muted-foreground">
            Seasons appear once you start watching. Set the status to Watching to track episodes.
          </p>
        ) : (
          <ul className="flex flex-col gap-3">
            {seasons.map((season) => (
              <SeasonRow key={season.id} showId={show.id} season={season} editor={editor} />
            ))}
          </ul>
        )}
      </section>

      {details && <BackdropGallery backdrops={details.backdrops} title={title} />}

      <div className="flex justify-end border-t pt-4">
        <Button variant="ghost" size="lg" className="text-destructive" onClick={remove}>
          <Trash2 aria-hidden />
          Remove from library
        </Button>
      </div>
    </>
  );
}

function SeasonRow({
  showId,
  season,
  editor,
}: {
  showId: number;
  season: Season;
  editor: ReturnType<typeof useShowEditor>;
}) {
  const ratingId = useId();
  const [open, setOpen] = useState(false);
  const { watchedCount: watched, episodeCount: count, airedEpisodeCount: aired } = season;

  return (
    <li className="overflow-hidden rounded-2xl border bg-card">
      <div className="flex flex-col gap-4 p-4 md:flex-row md:items-center md:gap-6">
        <div className="flex min-w-0 flex-1 flex-col gap-1.5">
          <div className="flex items-baseline justify-between gap-3">
            <h3 className="font-semibold">{season.name}</h3>
            <span className="text-[13px] text-muted-foreground tabular-nums">
              {watched}/{count} episodes
            </span>
          </div>
          <p className="text-[13px] text-muted-foreground">
            {season.airDate ? formatDate(season.airDate) : "Air date TBA"}
            {aired > 0 && aired < count && ` · ${aired} of ${count} aired`}
          </p>
          <ProgressBar value={watched} max={count} label={`${season.name} progress`} />
        </div>
        <div className="flex items-center gap-1.5">
          <Button
            variant="outline"
            size="icon-lg"
            className="size-10"
            aria-label={`Unmark last episode of ${season.name}`}
            disabled={watched === 0}
            onClick={() => editor.setWatched(season, watched - 1)}
          >
            <Minus aria-hidden />
          </Button>
          <Button
            variant="outline"
            size="icon-lg"
            className="size-10"
            aria-label={`Mark next episode of ${season.name} watched`}
            disabled={watched === count}
            onClick={() => editor.setWatched(season, watched + 1)}
          >
            <Plus aria-hidden />
          </Button>
          <Button
            variant="outline"
            size="lg"
            className="h-10"
            aria-label={`Mark all aired episodes of ${season.name} watched`}
            disabled={watched >= aired}
            onClick={() => editor.setWatched(season, aired)}
          >
            All
          </Button>
        </div>
        <div className="flex flex-col gap-0.5 md:w-60">
          <div className="flex items-baseline justify-between text-[13px] text-muted-foreground">
            <span id={ratingId}>Rating</span>
            <span className="flex items-center gap-2">
              {season.rating != null ? `${season.rating} / 10` : "Not rated"}
              {season.rating != null && (
                <button
                  type="button"
                  onClick={() => editor.rateSeason(season, null)}
                  aria-label={`Clear rating of ${season.name}`}
                  className="cursor-pointer font-medium text-primary hover:underline"
                >
                  Clear
                </button>
              )}
            </span>
          </div>
          <RatingInput
            value={season.rating == null ? null : season.rating / 2}
            onChange={(stars) => editor.rateSeason(season, stars * 2)}
            labelledBy={ratingId}
            labelFor={(stars) => `Rate ${season.name} ${stars * 2} of 10`}
          />
        </div>
      </div>
      <button
        type="button"
        aria-expanded={open}
        onClick={() => setOpen(!open)}
        className={cn(
          "flex min-h-11 w-full cursor-pointer items-center justify-between gap-2 border-t px-4 text-[13px] font-medium outline-ring -outline-offset-2 focus-visible:outline-2",
          open && "bg-muted/30",
        )}
      >
        {open ? "Hide episodes" : `Episodes (${count})`}
        <ChevronDown
          aria-hidden
          className={cn("size-4 text-muted-foreground transition-transform", open && "rotate-180")}
        />
      </button>
      {open && (
        <EpisodeList
          showId={showId}
          season={season}
          onWatched={(n) => editor.setWatched(season, n)}
        />
      )}
    </li>
  );
}
