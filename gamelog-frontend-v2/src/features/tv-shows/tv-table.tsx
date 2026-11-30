import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { ProgressBar } from "@/components/progress-bar";
import { ProviderLogos } from "@/components/vod-providers";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { timeAgo } from "@/lib/format";
import { nextEpisodeLine } from "./tmdb";
import { trackingMeta } from "./tracking";
import { TVPoster } from "./tv-poster";
import type { TVShowListItem } from "./types";

export function TVTable({ shows }: { shows: TVShowListItem[] }) {
  return (
    <div className="overflow-x-auto rounded-2xl border bg-card">
      <table className="w-full text-left text-sm">
        <thead className="border-b text-[11.5px] tracking-wide text-muted-foreground uppercase">
          <tr>
            <th scope="col" className="w-14 py-2.5 pl-4">
              <span className="sr-only">Poster</span>
            </th>
            <th scope="col" className="px-3 py-2.5 font-semibold">
              Title
            </th>
            <th scope="col" className="px-3 py-2.5 font-semibold">
              Status
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold sm:table-cell">
              Progress
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold md:table-cell">
              Next episode
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold lg:table-cell">
              Where to watch
            </th>
            <th scope="col" className="hidden px-3 py-2.5 pr-4 font-semibold lg:table-cell">
              Updated
            </th>
          </tr>
        </thead>
        <tbody>
          {shows.map((show) => (
            <TVRow key={show.id} show={show} />
          ))}
        </tbody>
      </table>
    </div>
  );
}

function TVRow({ show }: { show: TVShowListItem }) {
  const meta = trackingMeta[show.trackingType];
  const tracksEpisodes = show.trackingType !== "WISHLIST" && show.numberOfEpisodes > 0;
  const { title, subtitle } = localizedTitle(show.name, show.originalName, useContentLanguage());
  const details = [subtitle, show.firstAirDate ? show.firstAirDate.slice(0, 4) : "TBA"]
    .filter(Boolean)
    .join(" · ");

  return (
    <tr className="border-b last:border-b-0 hover:bg-accent/40">
      <td className="py-2 pl-4">
        <TVPoster posterPath={show.posterPath} size="w92" className="w-9 rounded-md" />
      </td>
      <td className="px-3 py-2">
        <Link
          to="/tv-shows/library/$showId"
          params={{ showId: show.id }}
          className="font-semibold hover:underline"
        >
          {title}
        </Link>
        <div className="text-[12.5px] text-muted-foreground">{details}</div>
      </td>
      <td className="px-3 py-2">
        <span
          className={cn(
            "inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold whitespace-nowrap",
            meta.chip,
          )}
        >
          {meta.label}
        </span>
      </td>
      <td className="hidden px-3 py-2 sm:table-cell">
        {tracksEpisodes ? (
          <div className="flex w-28 flex-col gap-1.5">
            <span className="text-[12.5px] text-muted-foreground tabular-nums">
              {show.totalWatchedEpisodes}/{show.numberOfEpisodes}
            </span>
            <ProgressBar
              value={show.totalWatchedEpisodes}
              max={show.numberOfEpisodes}
              label={`${show.name} progress`}
            />
          </div>
        ) : (
          <span className="text-muted-foreground">-</span>
        )}
      </td>
      <td className="hidden px-3 py-2 text-muted-foreground md:table-cell">
        {tracksEpisodes ? (nextEpisodeLine(show) ?? "All watched") : "-"}
      </td>
      <td className="hidden px-3 py-2 lg:table-cell">
        {show.vodProviders.length > 0 ? (
          <ProviderLogos providers={show.vodProviders} className="static" />
        ) : (
          <span className="text-muted-foreground">-</span>
        )}
      </td>
      <td className="hidden px-3 py-2 pr-4 whitespace-nowrap text-muted-foreground lg:table-cell">
        {timeAgo(show.updatedAt)}
      </td>
    </tr>
  );
}
