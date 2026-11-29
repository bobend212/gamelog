import { Link } from "@tanstack/react-router";
import { ProviderLogos } from "@/components/vod-providers";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { MoviePoster } from "./movie-poster";
import type { MovieListItem } from "./types";

export function MovieCard({ movie }: { movie: MovieListItem }) {
  const { title, subtitle } = localizedTitle(
    movie.title,
    movie.originalTitle,
    useContentLanguage(),
  );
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
        <ProviderLogos providers={movie.vodProviders} />
      </span>
      <span className="flex min-w-0 flex-col gap-0.5">
        <span className="line-clamp-2 text-[14.5px] leading-snug font-semibold">{title}</span>
        {subtitle && (
          <span className="truncate text-[12.5px] text-muted-foreground">{subtitle}</span>
        )}
        {details && <span className="truncate text-[12.5px] text-muted-foreground">{details}</span>}
      </span>
    </Link>
  );
}
