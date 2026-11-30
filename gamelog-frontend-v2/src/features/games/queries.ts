import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";
import { api, unwrap } from "@/api/client";
import type { GameSort, GameStatus } from "./types";

export type LibraryFilters = {
  status: GameStatus | "ALL";
  q: string;
  sort: GameSort;
  dir: "ASC" | "DESC";
};

export const LIBRARY_PAGE_SIZE = 48;

export const gamesDashboardQuery = queryOptions({
  queryKey: ["games", "dashboard"],
  queryFn: () => unwrap(api.GET("/api/games/dashboard")),
});

export const playingGamesQuery = queryOptions({
  queryKey: ["games", "playing"],
  queryFn: () =>
    unwrap(
      api.GET("/api/games", {
        params: { query: { status: "PLAYING", size: 20, sortBy: "UPDATED_AT" } },
      }),
    ),
});

export function libraryQuery(filters: LibraryFilters) {
  return infiniteQueryOptions({
    queryKey: ["games", "library", filters],
    queryFn: ({ pageParam }) =>
      unwrap(
        api.GET("/api/games", {
          params: {
            query: {
              page: pageParam,
              size: LIBRARY_PAGE_SIZE,
              status: filters.status,
              search: filters.q,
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

export const wishlistQuery = queryOptions({
  queryKey: ["games", "wishlist"],
  queryFn: () =>
    unwrap(
      api.GET("/api/games", {
        params: {
          query: { status: "WISHLIST", size: 100, sortBy: "RELEASE_DATE", sortDirection: "DESC" },
        },
      }),
    ),
});

export function igdbSearchQuery(query: string) {
  return queryOptions({
    queryKey: ["games", "igdb-search", query],
    queryFn: () => unwrap(api.GET("/api/games/search", { params: { query: { query } } })),
    enabled: query.length >= 2,
  });
}

export function gameDetailsQuery(id: number) {
  return queryOptions({
    queryKey: ["games", "details", id],
    queryFn: () => unwrap(api.GET("/api/games/details/{id}", { params: { path: { id } } })),
    staleTime: 5 * 60 * 1000,
  });
}
