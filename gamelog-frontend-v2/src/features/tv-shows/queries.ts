import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";
import { api, unwrap } from "@/api/client";
import type { SortDir } from "@/components/library-controls";
import type { ContentLanguage } from "@/lib/content-language";
import { type ProviderChoice, providerParams } from "@/lib/search-params";
import type { TrackingType, TVShowSort } from "./types";

export type TVLibraryFilters = {
  type: TrackingType | "ALL";
  q: string;
  provider?: ProviderChoice;
  sort: TVShowSort;
  dir: SortDir;
};

export const TV_PAGE_SIZE = 48;

export function tvStatsQuery(provider?: ProviderChoice) {
  return queryOptions({
    queryKey: ["tv-shows", "stats", provider],
    queryFn: () =>
      unwrap(api.GET("/api/tv-shows/stats", { params: { query: providerParams(provider) } })),
  });
}

export function tvLibraryQuery(filters: TVLibraryFilters, language: ContentLanguage) {
  return infiniteQueryOptions({
    queryKey: ["tv-shows", "library", filters, language],
    queryFn: ({ pageParam }) =>
      unwrap(
        api.GET("/api/tv-shows", {
          params: {
            query: {
              page: pageParam,
              size: TV_PAGE_SIZE,
              search: filters.q,
              ...providerParams(filters.provider),
              ...(filters.type === "ALL" ? {} : { trackingType: filters.type }),
              sortBy: filters.sort,
              sortDirection: filters.dir,
              language,
            },
          },
        }),
      ),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
  });
}

export function tvProvidersQuery(type: TrackingType | "ALL") {
  return queryOptions({
    queryKey: ["tv-shows", "providers", type],
    queryFn: () =>
      unwrap(
        api.GET("/api/tv-shows/providers", {
          params: { query: type === "ALL" ? {} : { trackingType: type } },
        }),
      ),
  });
}

export function tvShowQuery(id: number) {
  return queryOptions({
    queryKey: ["tv-shows", "details", id],
    queryFn: () =>
      unwrap(api.GET("/api/tv-shows/{tvShowId}", { params: { path: { tvShowId: id } } })),
  });
}

export function tvShowOverviewQuery(id: number, language: ContentLanguage) {
  return queryOptions({
    queryKey: ["tv-overview", id, language],
    queryFn: () =>
      unwrap(
        api.GET("/api/tv-shows/{tvShowId}/overview", {
          params: { path: { tvShowId: id }, query: { language } },
        }),
      ),
    staleTime: 60 * 60 * 1000,
  });
}

export function seasonEpisodesQuery(
  showId: number,
  seasonNumber: number,
  language: ContentLanguage,
) {
  return queryOptions({
    queryKey: ["tv-episodes", showId, seasonNumber, language],
    queryFn: () =>
      unwrap(
        api.GET("/api/tv-shows/{tvShowId}/seasons/{seasonNumber}/episodes", {
          params: { path: { tvShowId: showId, seasonNumber }, query: { language } },
        }),
      ),
    staleTime: 60 * 60 * 1000,
  });
}

export function tmdbTVSearchQuery(query: string) {
  return queryOptions({
    queryKey: ["tv-shows", "tmdb-search", query],
    queryFn: () => unwrap(api.GET("/api/tv-shows/search", { params: { query: { query } } })),
    enabled: query.length >= 2,
  });
}

export function tvByTypeQuery(trackingType: TrackingType) {
  return queryOptions({
    queryKey: ["tv-shows", "by-type", trackingType],
    queryFn: () =>
      unwrap(api.GET("/api/tv-shows", { params: { query: { trackingType, size: 100 } } })),
  });
}
