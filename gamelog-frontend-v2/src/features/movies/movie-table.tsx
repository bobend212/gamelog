import { Link } from "@tanstack/react-router";
import { ProviderLogos } from "@/components/vod-providers";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { formatDate } from "@/lib/format";
import { MoviePoster } from "./movie-poster";
import type { MovieListItem } from "./types";

export function MovieTable({ movies }: { movies: MovieListItem[] }) {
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
            <th scope="col" className="hidden px-3 py-2.5 font-semibold sm:table-cell">
              Released
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold md:table-cell">
              Genres
            </th>
            <th scope="col" className="px-3 py-2.5 pr-4 font-semibold">
              Where to watch
            </th>
          </tr>
        </thead>
        <tbody>
          {movies.map((movie) => (
            <MovieRow key={movie.id} movie={movie} />
          ))}
        </tbody>
      </table>
    </div>
  );
}

function MovieRow({ movie }: { movie: MovieListItem }) {
  const { title, subtitle } = localizedTitle(
    movie.title,
    movie.originalTitle,
    useContentLanguage(),
  );
  const details = [subtitle, movie.releaseDate?.slice(0, 4)].filter(Boolean).join(" · ");

  return (
    <tr className="border-b last:border-b-0 hover:bg-accent/40">
      <td className="py-2 pl-4">
        <MoviePoster path={movie.poster} size="w92" className="w-9 rounded-md" />
      </td>
      <td className="px-3 py-2">
        <Link
          to="/movies/$movieId"
          params={{ movieId: movie.id }}
          className="font-semibold hover:underline"
        >
          {title}
        </Link>
        {details && <div className="text-[12.5px] text-muted-foreground">{details}</div>}
      </td>
      <td className="hidden px-3 py-2 whitespace-nowrap text-muted-foreground sm:table-cell">
        {movie.availableDate ? formatDate(movie.availableDate) : "-"}
      </td>
      <td className="hidden px-3 py-2 text-muted-foreground md:table-cell">
        {movie.genres.length > 0 ? movie.genres.slice(0, 3).join(", ") : "-"}
      </td>
      <td className="px-3 py-2 pr-4">
        {movie.vodProviders.length > 0 ? (
          <ProviderLogos providers={movie.vodProviders} className="static" />
        ) : (
          <span className="text-muted-foreground">-</span>
        )}
      </td>
    </tr>
  );
}
