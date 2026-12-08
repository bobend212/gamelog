import { api, unwrap } from "@/api/client";
import { SyncDialog } from "@/components/sync-dialog";
import { gameStatuses } from "./status";
import type { GameStatus } from "./types";

const PLAYING_AND_WISHLIST = "PLAYING_AND_WISHLIST";
const first = { value: PLAYING_AND_WISHLIST, label: "Playing and wishlist" } as const;
const options = gameStatuses.map((s) => ({ value: s.status, label: s.label }));

const statusesOf = (scope: GameStatus | typeof PLAYING_AND_WISHLIST): GameStatus[] =>
  scope === PLAYING_AND_WISHLIST ? ["PLAYING", "WISHLIST"] : [scope];

export function GameSyncDialog() {
  return (
    <SyncDialog
      source="IGDB"
      description="Refreshes titles, release dates and covers in every library. Ratings, notes and play time stay as they are."
      noun={{ one: "game", many: "games" }}
      first={first}
      options={options}
      queryKey={["games"]}
      sync={(scope) =>
        scope === "ALL"
          ? unwrap(api.PATCH("/api/sync/games/all"))
          : unwrap(
              api.PATCH("/api/sync/games", { params: { query: { status: statusesOf(scope) } } }),
            )
      }
    />
  );
}
