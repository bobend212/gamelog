import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { ProgressBar } from "@/components/progress-bar";
import { ProviderLogos } from "@/components/vod-providers";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { nextEpisodeLine } from "./tmdb";
import { trackingMeta } from "./tracking";
import { TVPoster } from "./tv-poster";
import type { TVShowListItem } from "./types";

export function TVCard({ show }: { show: TVShowListItem }) {
  const meta = trackingMeta[show.trackingType];
  const tracksEpisodes = show.trackingType !== "WISHLIST" && show.numberOfEpisodes > 0;
  const { title, subtitle } = localizedTitle(show.name, show.originalName, useContentLanguage());

  return (
    <Link
      to="/tv-shows/library/$showId"
      params={{ showId: show.id }}
      className="group flex min-w-0 flex-col gap-2.5"
    >
      <span className="relative block rounded-xl transition-transform duration-200 group-hover:-translate-y-0.5">
        <TVPoster posterPath={show.posterPath} className="w-full rounded-xl" />
        <span className="absolute top-2 left-2 inline-flex items-center gap-1.5 rounded-full bg-black/75 px-2.5 py-1 text-[11.5px] font-semibold text-white">
          <span className={cn("size-1.5 rounded-full", meta.dot)} aria-hidden />
          {meta.label}
        </span>
        <ProviderLogos providers={show.vodProviders} />
      </span>
      <span className="flex min-w-0 flex-col gap-1.5">
        <span className="flex min-w-0 flex-col gap-0.5">
          <span className="line-clamp-2 text-[14.5px] leading-snug font-semibold">{title}</span>
          {subtitle && (
            <span className="truncate text-[12.5px] text-muted-foreground">{subtitle}</span>
          )}
        </span>
        {tracksEpisodes ? (
          <>
            <span className="flex items-center justify-between gap-2 text-[12.5px] text-muted-foreground">
              <span className="truncate">{nextEpisodeLine(show) ?? "All watched"}</span>
              <span className="shrink-0 tabular-nums">
                {show.totalWatchedEpisodes}/{show.numberOfEpisodes}
              </span>
            </span>
            <ProgressBar
              value={show.totalWatchedEpisodes}
              max={show.numberOfEpisodes}
              label={`${show.name} progress`}
            />
          </>
        ) : (
          <span className="text-[12.5px] text-muted-foreground">
            {show.firstAirDate ? show.firstAirDate.slice(0, 4) : "TBA"}
            {show.numberOfSeasons > 0 &&
              ` · ${show.numberOfSeasons} ${show.numberOfSeasons === 1 ? "season" : "seasons"}`}
          </span>
        )}
      </span>
    </Link>
  );
}
