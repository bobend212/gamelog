import { api, unwrap } from "@/api/client";
import { SyncDialog } from "@/components/sync-dialog";

export function MovieSyncDialog() {
  return (
    <SyncDialog
      source="TMDB"
      description="Refreshes where every movie is streaming and its release dates. To refresh a title, genres or poster, open the movie."
      noun={{ one: "movie", many: "movies" }}
      options={[]}
      queryKey={["movies"]}
      sync={() => unwrap(api.PATCH("/api/sync/movies"))}
    />
  );
}
