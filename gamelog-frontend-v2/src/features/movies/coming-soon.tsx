import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { LoadError } from "@/components/load-error";
import { type ContentLanguage, localizedTitle, useContentLanguage } from "@/lib/content-language";
import { countdown, daysBetween, formatDate, todayIso } from "@/lib/format";
import { MoviePoster } from "./movie-poster";
import { upcomingMoviesQuery } from "./queries";
import type { MovieListItem } from "./types";

export function ComingSoon({ q, genre }: { q: string; genre?: number }) {
  const language = useContentLanguage();
  const { data, isError, refetch } = useQuery(upcomingMoviesQuery(q, language, genre));
  const today = todayIso();

  if (isError) return <LoadError onRetry={() => refetch()} />;
  if (!data || data.content.length === 0) return null;

  return (
    <section aria-labelledby="coming-soon" className="flex flex-col gap-3">
      <h2 id="coming-soon" className="text-xl font-semibold tracking-tight">
        Coming soon
      </h2>
      <ul className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-3">
        {data.content.map((movie) => (
          <li key={movie.id}>
            <UpcomingCard movie={movie} today={today} language={language} />
          </li>
        ))}
      </ul>
    </section>
  );
}

function UpcomingCard({
  movie,
  today,
  language,
}: {
  movie: MovieListItem;
  today: string;
  language: ContentLanguage;
}) {
  const { title, subtitle } = localizedTitle(movie.title, movie.originalTitle, language);
  const days = movie.availableDate ? daysBetween(today, movie.availableDate) : null;

  return (
    <Link
      to="/movies/$movieId"
      params={{ movieId: movie.id }}
      className="flex h-full items-center gap-3.5 rounded-2xl border bg-card p-3 transition-colors hover:border-muted-foreground/40"
    >
      <MoviePoster path={movie.poster} size="w92" className="w-14 shrink-0 rounded-md" />
      <span className="flex min-w-0 flex-1 flex-col gap-0.5">
        <span className="truncate text-[14.5px] font-semibold">{title}</span>
        {subtitle && (
          <span className="truncate text-[12.5px] text-muted-foreground">{subtitle}</span>
        )}
        <span className="text-[13px] text-muted-foreground">
          {movie.availableDate ? formatDate(movie.availableDate) : "Date TBA"}
        </span>
      </span>
      {days != null && (
        <span
          className={cn(
            "shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold",
            days <= 30 ? "bg-primary/15 text-primary" : "bg-muted text-muted-foreground",
          )}
        >
          {countdown(days)}
        </span>
      )}
    </Link>
  );
}
