import { api, unwrap } from "@/api/client";
import { SyncDialog } from "@/components/sync-dialog";

export function MovieSyncDialog() {
  return (
    <SyncDialog
      source="TMDB"
      description="Refreshes every movie from TMDB: title, genres, poster, status, release dates and where it is streaming."
      noun={{ one: "movie", many: "movies" }}
      options={[]}
      queryKey={["movies"]}
      sync={() => unwrap(api.PATCH("/api/sync/movies"))}
    />
  );
}
