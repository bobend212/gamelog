import { queryOptions } from "@tanstack/react-query";
import { api, unwrap } from "@/api/client";

export const gamesDashboardQuery = queryOptions({
  queryKey: ["games", "dashboard"],
  queryFn: () => unwrap(api.GET("/api/games/dashboard")),
});

export const playingGamesQuery = queryOptions({
  queryKey: ["games", "list", { status: "PLAYING" }],
  queryFn: () =>
    unwrap(
      api.GET("/api/games", {
        params: { query: { status: "PLAYING", size: 20, sortBy: "UPDATED_AT" } },
      }),
    ),
});
