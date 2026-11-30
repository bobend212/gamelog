import type { components, operations } from "@/api/schema";

export type MovieListItem = components["schemas"]["MovieListResponse"];
export type Movie = components["schemas"]["MovieResponse"];
export type MoviePage = components["schemas"]["PageResponseMovieListResponse"];
export type MovieGenre = components["schemas"]["MovieGenreResponse"];
export type MovieSort = NonNullable<
  NonNullable<operations["getMovies"]["parameters"]["query"]>["sortBy"]
>;
