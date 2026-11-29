import { useQuery } from "@tanstack/react-query";
import { Link, useNavigate } from "@tanstack/react-router";
import { ChevronLeft, ExternalLink, RefreshCw, Trash2 } from "lucide-react";
import { useId } from "react";
import { Page } from "@/components/layout/page";
import { LoadError } from "@/components/load-error";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { type ContentLanguage, localizedTitle, useContentLanguage } from "@/lib/content-language";
import { countdown, daysBetween, formatDate, todayIso } from "@/lib/format";
import { tmdbImage } from "@/lib/tmdb";
import { MoviePoster } from "./movie-poster";
import { useRefreshMovie, useRemoveMovie } from "./mutations";
import { movieQuery } from "./queries";
import type { Movie } from "./types";

export function MoviePage({ id }: { id: number }) {
  const language = useContentLanguage();
  const { data, isPending, isError, refetch } = useQuery(movieQuery(id, language));

  return (
    <Page>
      <Link
        to="/movies"
        className="-mb-4 inline-flex min-h-9 items-center gap-1 self-start text-sm font-medium text-muted-foreground hover:text-foreground"
      >
        <ChevronLeft className="size-4" aria-hidden />
        Watchlist
      </Link>
      {isPending ? (
        <div className="flex flex-col gap-6">
          <Skeleton className="h-64 rounded-2xl" />
          <Skeleton className="h-24 rounded-2xl" />
        </div>
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <MovieContent movie={data} language={language} />
      )}
    </Page>
  );
}

function formatRuntime(minutes: number) {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  if (hours === 0) return `${rest} min`;
  return rest === 0 ? `${hours} h` : `${hours} h ${rest} min`;
}

function releaseText(date: string | null, today: string) {
  if (!date) return "Date TBA";
  return date > today
    ? `${formatDate(date)} (${countdown(daysBetween(today, date))})`
    : formatDate(date);
}

function localReleaseText(
  polish: string | null,
  world: string | null,
  language: ContentLanguage,
  today: string,
) {
  if (language === "PL" && !polish && world) return `${releaseText(world, today)} · Poland TBA`;
  return releaseText(language === "PL" ? polish : world, today);
}

function MovieContent({ movie, language }: { movie: Movie; language: ContentLanguage }) {
  const removeMovie = useRemoveMovie();
  const refresh = useRefreshMovie(movie.id);
  const navigate = useNavigate();
  const whereId = useId();
  const overviewId = useId();
  const today = todayIso();
  const { title, subtitle } = localizedTitle(movie.title, movie.originalTitle, language);
  const providers = movie.vodProviders;
  const meta = [
    movie.releaseDate?.slice(0, 4),
    movie.runtime > 0 && formatRuntime(movie.runtime),
    movie.status !== "Released" && movie.status,
  ]
    .filter(Boolean)
    .join(" · ");

  const remove = async () => {
    await navigate({ to: "/movies" });
    removeMovie(movie);
  };

  return (
    <>
      <header className="flex flex-wrap gap-6">
        <MoviePoster path={movie.poster} size="w500" className="w-32 shrink-0 rounded-xl md:w-48" />
        <div className="flex min-w-0 flex-1 basis-72 flex-col gap-3">
          <div>
            <h1 className="text-3xl font-semibold tracking-tight md:text-4xl">{title}</h1>
            {subtitle && <p className="mt-1 text-lg text-muted-foreground">{subtitle}</p>}
          </div>
          {meta && <p className="text-sm text-muted-foreground">{meta}</p>}
          {movie.genres.length > 0 && (
            <ul aria-label="Genres" className="flex flex-wrap gap-1.5">
              {movie.genres.map((genre) => (
                <li
                  key={genre}
                  className="rounded-full border px-2.5 py-0.5 text-xs font-medium text-muted-foreground"
                >
                  {genre}
                </li>
              ))}
            </ul>
          )}
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
            <dt className="text-muted-foreground">In cinemas</dt>
            <dd>{localReleaseText(movie.releaseDatePl, movie.releaseDate, language, today)}</dd>
            <dt className="text-muted-foreground">Digital</dt>
            <dd>
              {localReleaseText(
                movie.digitalReleaseDatePl,
                movie.digitalReleaseDate,
                language,
                today,
              )}
            </dd>
          </dl>
          <div className="flex flex-wrap gap-2 pt-1">
            <Button
              variant="outline"
              size="lg"
              disabled={refresh.isPending}
              onClick={() => refresh.mutate()}
            >
              <RefreshCw className={refresh.isPending ? "animate-spin" : undefined} aria-hidden />
              {refresh.isPending ? "Refreshing..." : "Refresh from TMDB"}
            </Button>
            <Button variant="outline" size="lg" asChild>
              <a
                href={`https://www.themoviedb.org/movie/${movie.tmdbId}`}
                target="_blank"
                rel="noreferrer"
              >
                <ExternalLink aria-hidden />
                View on TMDB
              </a>
            </Button>
          </div>
        </div>
      </header>

      <section aria-labelledby={whereId} className="flex flex-col gap-3">
        <h2 id={whereId} className="text-xl font-semibold tracking-tight">
          Where to watch
        </h2>
        {providers.length > 0 ? (
          <ul className="flex flex-wrap gap-2">
            {providers.map((provider) => (
              <li
                key={provider.id}
                className="flex items-center gap-2.5 rounded-xl border bg-card py-1.5 pr-3.5 pl-1.5"
              >
                {provider.logoPath && (
                  <img
                    src={tmdbImage(provider.logoPath, "w92")}
                    alt=""
                    className="size-8 rounded-lg"
                  />
                )}
                <span className="text-sm font-medium">{provider.name}</span>
              </li>
            ))}
          </ul>
        ) : (
          <p className="text-sm text-muted-foreground">
            Not on any streaming service in Poland yet.
          </p>
        )}
        <p className="text-xs text-muted-foreground">Streaming data by JustWatch.</p>
      </section>

      {movie.overview && (
        <section aria-labelledby={overviewId} className="flex flex-col gap-3">
          <h2 id={overviewId} className="text-xl font-semibold tracking-tight">
            Overview
          </h2>
          <p className="max-w-3xl text-[15px] leading-relaxed text-muted-foreground">
            {movie.overview}
          </p>
        </section>
      )}

      <div className="flex justify-end border-t pt-4">
        <Button variant="ghost" size="lg" className="text-destructive" onClick={remove}>
          <Trash2 aria-hidden />
          Remove from watchlist
        </Button>
      </div>
    </>
  );
}
