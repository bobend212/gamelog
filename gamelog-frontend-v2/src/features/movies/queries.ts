import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";
import { api, unwrap } from "@/api/client";
import { type ProviderChoice, providerParams } from "@/lib/search-params";

export type WatchlistFilters = { provider?: ProviderChoice; q: string; genre?: number };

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
              ...providerParams(filters.provider),
              genre: filters.genre,
              availability: "RELEASED",
            },
          },
        }),
      ),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
  });
}

export function upcomingMoviesQuery(q: string, genre?: number) {
  return queryOptions({
    queryKey: ["movies", "upcoming", q, genre],
    queryFn: () =>
      unwrap(
        api.GET("/api/movies", {
          params: { query: { search: q, genre, availability: "UPCOMING", size: 100 } },
        }),
      ),
  });
}

export function movieProvidersQuery(genre?: number) {
  return queryOptions({
    queryKey: ["movies", "providers", genre],
    queryFn: () => unwrap(api.GET("/api/movies/providers", { params: { query: { genre } } })),
  });
}

export function movieGenresQuery(provider?: ProviderChoice) {
  return queryOptions({
    queryKey: ["movies", "genres", provider],
    queryFn: () =>
      unwrap(api.GET("/api/movies/genres", { params: { query: providerParams(provider) } })),
  });
}

export function myServicesMovieCountQuery(genre?: number) {
  return queryOptions({
    queryKey: ["movies", "my-services-count", genre],
    queryFn: async () =>
      (
        await unwrap(
          api.GET("/api/movies", { params: { query: { subscribed: true, genre, size: 1 } } }),
        )
      ).totalElements,
  });
}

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
