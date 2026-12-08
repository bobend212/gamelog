import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { LoadError } from "@/components/load-error";
import { ProgressBar } from "@/components/progress-bar";
import { Skeleton } from "@/components/ui/skeleton";
import { ProviderLogos } from "@/components/vod-providers";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { timeAgo } from "@/lib/format";
import { tvByTypeQuery } from "../queries";
import { nextEpisodeLine } from "../tmdb";
import { TVPoster } from "../tv-poster";
import type { TVShowListItem } from "../types";

const SHOWN = 6;

export function ContinueWatching() {
  const { data, isPending, isError, refetch } = useQuery(tvByTypeQuery("WATCHING"));

  return (
    <section aria-labelledby="continue-watching" className="flex flex-col gap-3">
      <div className="flex items-baseline justify-between gap-3">
        <h2 id="continue-watching" className="text-xl font-semibold tracking-tight">
          Continue watching
        </h2>
        {data && data.totalElements > SHOWN && (
          <Link
            to="/tv-shows/library"
            search={{ type: "WATCHING" }}
            className="text-sm font-medium text-muted-foreground hover:text-foreground"
          >
            See all {data.totalElements}
          </Link>
        )}
      </div>
      {isPending ? (
        <Skeleton className="h-40 rounded-2xl lg:w-1/2" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : data.content.length === 0 ? (
        <p className="rounded-2xl border border-dashed p-5 text-sm text-muted-foreground">
          Nothing in progress. Pick something from your wishlist.
        </p>
      ) : (
        <ul className="grid grid-cols-1 gap-4 lg:grid-cols-2">
          {data.content.slice(0, SHOWN).map((show) => (
            <li key={show.id}>
              <WatchingCard show={show} />
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function WatchingCard({ show }: { show: TVShowListItem }) {
  const { title } = localizedTitle(show.name, show.originalName, useContentLanguage());

  return (
    <Link
      to="/tv-shows/library/$showId"
      params={{ showId: show.id }}
      className="flex h-full gap-5 rounded-2xl border bg-card p-4 transition-colors hover:border-muted-foreground/40"
    >
      <span className="relative h-fit w-24 shrink-0 md:w-28">
        <TVPoster posterPath={show.posterPath} className="w-full" />
        <ProviderLogos providers={show.vodProviders} />
      </span>
      <div className="flex min-w-0 flex-1 flex-col gap-1.5 py-1">
        <h3 className="text-lg leading-snug font-semibold tracking-tight md:text-xl">{title}</h3>
        <p className="text-sm text-muted-foreground">
          {nextEpisodeLine(show) ?? "All episodes watched"}
        </p>
        <div className="mt-auto flex flex-col gap-1.5">
          <p className="flex flex-wrap justify-between gap-x-3 text-[13px] text-muted-foreground">
            <span className="whitespace-nowrap">
              {show.totalWatchedEpisodes} of {show.numberOfEpisodes} episodes
            </span>
            <span className="whitespace-nowrap">Updated {timeAgo(show.updatedAt)}</span>
          </p>
          <ProgressBar
            value={show.totalWatchedEpisodes}
            max={show.numberOfEpisodes}
            label={`${show.name} progress`}
          />
        </div>
      </div>
    </Link>
  );
}
