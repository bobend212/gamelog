import { createFileRoute } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { Page, PageHeader } from "@/components/layout/page";
import { Button } from "@/components/ui/button";
import { useOpenAdd } from "@/features/add/add-dialog";
import { GameSyncDialog } from "@/features/games/game-sync-dialog";
import { GamesAndHours, RecentlyUpdated } from "@/features/games/overview/dashboard-panels";
import { LibraryStats } from "@/features/games/overview/library-stats";
import { NowPlaying } from "@/features/games/overview/now-playing";
import { WishlistReleases } from "@/features/games/overview/wishlist-releases";

export const Route = createFileRoute("/games/")({
  component: GamesOverview,
});

function GamesOverview() {
  const openAdd = useOpenAdd();

  return (
    <Page>
      <PageHeader
        eyebrow="Games"
        title="Overview"
        actions={
          <>
            <GameSyncDialog />
            <Button size="lg" onClick={() => openAdd("games")}>
              <Plus aria-hidden />
              Add game
            </Button>
          </>
        }
      />
      <NowPlaying />
      <LibraryStats />
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <WishlistReleases />
      </div>
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <GamesAndHours />
        <RecentlyUpdated />
      </div>
    </Page>
  );
}
