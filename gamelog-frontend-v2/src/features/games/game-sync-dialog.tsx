import { api, unwrap } from "@/api/client";
import { SyncDialog } from "@/components/sync-dialog";
import { gameStatuses } from "./status";

const options = gameStatuses.map((s) => ({ value: s.status, label: s.label }));

export function GameSyncDialog() {
  return (
    <SyncDialog
      source="IGDB"
      description="Refreshes titles, release dates and covers. Your ratings, notes and play time stay as they are."
      noun={{ one: "game", many: "games" }}
      options={options}
      queryKey={["games"]}
      sync={(scope) =>
        scope === "ALL"
          ? unwrap(api.PATCH("/api/sync/games/all"))
          : unwrap(api.PATCH("/api/sync/games", { params: { query: { status: scope } } }))
      }
    />
  );
}
