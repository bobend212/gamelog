import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";
import { api, unwrap } from "@/api/client";
import type { SortDir } from "@/components/library-controls";
import type { ContentLanguage } from "@/lib/content-language";
import { type ProviderChoice, providerParams } from "@/lib/search-params";
import type { MovieSort } from "./types";

export type WatchlistFilters = {
  provider?: ProviderChoice;
  q: string;
  genre?: number;
  sort: MovieSort;
  dir: SortDir;
};

export const MOVIES_PAGE_SIZE = 48;

export function watchlistQuery(filters: WatchlistFilters, language: ContentLanguage) {
  return infiniteQueryOptions({
    queryKey: ["movies", "watchlist", filters, language],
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
              language,
              sortBy: filters.sort,
              sortDirection: filters.dir,
            },
          },
        }),
      ),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
  });
}

export function upcomingMoviesQuery(q: string, language: ContentLanguage, genre?: number) {
  return queryOptions({
    queryKey: ["movies", "upcoming", q, genre, language],
    queryFn: () =>
      unwrap(
        api.GET("/api/movies", {
          params: { query: { search: q, genre, availability: "UPCOMING", size: 100, language } },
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

export function movieGenresQuery(language: ContentLanguage, provider?: ProviderChoice) {
  return queryOptions({
    queryKey: ["movies", "genres", provider, language],
    queryFn: () =>
      unwrap(
        api.GET("/api/movies/genres", {
          params: { query: { ...providerParams(provider), language } },
        }),
      ),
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

export function movieQuery(id: number, language: ContentLanguage) {
  return queryOptions({
    queryKey: ["movies", "details", id, language],
    queryFn: () =>
      unwrap(api.GET("/api/movies/{id}", { params: { path: { id }, query: { language } } })),
  });
}

export function tmdbMovieSearchQuery(query: string) {
  return queryOptions({
    queryKey: ["movies", "tmdb-search", query],
    queryFn: () => unwrap(api.GET("/api/movies/search", { params: { query: { query } } })),
    enabled: query.length >= 2,
  });
}
