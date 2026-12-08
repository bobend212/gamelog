import { api, unwrap } from "@/api/client";
import { SyncDialog } from "@/components/sync-dialog";
import { trackingTypes } from "./tracking";

const options = trackingTypes.map((t) => ({ value: t.type, label: t.label }));

export function TVSyncDialog() {
  return (
    <SyncDialog
      source="TMDB"
      description="Refreshes titles, air dates, posters, streaming services and new seasons in every library. Watched episodes and ratings stay as they are."
      noun={{ one: "TV show", many: "TV shows" }}
      options={options}
      queryKey={["tv-shows"]}
      sync={(scope) =>
        scope === "ALL"
          ? unwrap(api.PATCH("/api/sync/tv-shows/all"))
          : unwrap(api.PATCH("/api/sync/tv-shows", { params: { query: { trackingType: scope } } }))
      }
    />
  );
}
