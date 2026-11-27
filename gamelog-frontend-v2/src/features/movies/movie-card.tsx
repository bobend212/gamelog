import { Link } from "@tanstack/react-router";
import { parseProvider, tmdbImage } from "@/lib/tmdb";
import { MoviePoster, originalTitleOf } from "./movie-poster";
import type { MovieListItem } from "./types";

const SHOWN_PROVIDERS = 3;

export function MovieCard({ movie }: { movie: MovieListItem }) {
  const providers = movie.vodProviders.map(parseProvider);
  const original = originalTitleOf(movie);
  const details = [movie.releaseDate?.slice(0, 4), movie.genres.slice(0, 2).join(", ")]
    .filter(Boolean)
    .join(" · ");

  return (
    <Link
      to="/movies/$movieId"
      params={{ movieId: movie.id }}
      className="group flex min-w-0 flex-col gap-2.5"
    >
      <span className="relative block rounded-xl transition-transform duration-200 group-hover:-translate-y-0.5">
        <MoviePoster path={movie.poster} className="w-full rounded-xl" />
        {providers.length > 0 && (
          <span className="absolute bottom-2 left-2 flex items-center gap-1">
            {providers.slice(0, SHOWN_PROVIDERS).map((provider) => (
              <img
                key={provider.name}
                src={tmdbImage(provider.logo, "w92")}
                alt=""
                className="size-6 rounded-md ring-1 ring-black/40"
              />
            ))}
            {providers.length > SHOWN_PROVIDERS && (
              <span className="flex h-6 items-center rounded-md bg-black/75 px-1.5 text-[11px] font-semibold text-white">
                +{providers.length - SHOWN_PROVIDERS}
              </span>
            )}
            <span className="sr-only">On {providers.map((p) => p.name).join(", ")}</span>
          </span>
        )}
      </span>
      <span className="flex min-w-0 flex-col gap-0.5">
        <span className="line-clamp-2 text-[14.5px] leading-snug font-semibold">{movie.title}</span>
        {original && (
          <span className="truncate text-[12.5px] text-muted-foreground">{original}</span>
        )}
        {details && <span className="truncate text-[12.5px] text-muted-foreground">{details}</span>}
      </span>
    </Link>
  );
}
