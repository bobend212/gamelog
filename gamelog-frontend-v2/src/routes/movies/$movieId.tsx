import { createFileRoute, notFound } from "@tanstack/react-router";
import { MoviePage } from "@/features/movies/movie-page";

export const Route = createFileRoute("/movies/$movieId")({
  params: {
    parse: ({ movieId }) => {
      const id = Number(movieId);
      if (!Number.isInteger(id)) throw notFound();
      return { movieId: id };
    },
    stringify: ({ movieId }) => ({ movieId: String(movieId) }),
  },
  component: MovieRoute,
});

function MovieRoute() {
  const { movieId } = Route.useParams();
  return <MoviePage id={movieId} />;
}
