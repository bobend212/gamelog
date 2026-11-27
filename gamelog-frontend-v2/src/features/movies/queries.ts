import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";
import { api, unwrap } from "@/api/client";

export type WatchlistFilters = { provider: string; q: string };

export const MOVIES_PAGE_SIZE = 48;

export function watchlistQuery(filters: WatchlistFilters) {
  return infiniteQueryOptions({
    queryKey: ["movies", "watchlist", filters],
    queryFn: ({ pageParam }) =>
      unwrap(
        api.GET("/api/movies", {
          params: {
            query: {
              page: pageParam,
              size: MOVIES_PAGE_SIZE,
              search: filters.q,
              provider: filters.provider,
              availability: "RELEASED",
            },
          },
        }),
      ),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
  });
}

export function upcomingMoviesQuery(q: string) {
  return queryOptions({
    queryKey: ["movies", "upcoming", q],
    queryFn: () =>
      unwrap(
        api.GET("/api/movies", {
          params: { query: { search: q, availability: "UPCOMING", size: 100 } },
        }),
      ),
  });
}

export const movieProvidersQuery = queryOptions({
  queryKey: ["movies", "providers"],
  queryFn: () => unwrap(api.GET("/api/movies/providers")),
});

export function movieQuery(id: number) {
  return queryOptions({
    queryKey: ["movies", "details", id],
    queryFn: () => unwrap(api.GET("/api/movies/{id}", { params: { path: { id } } })),
  });
}

export function tmdbMovieSearchQuery(query: string) {
  return queryOptions({
    queryKey: ["movies", "tmdb-search", query],
    queryFn: () => unwrap(api.GET("/api/movies/search", { params: { query: { query } } })),
    enabled: query.length >= 2,
  });
}
