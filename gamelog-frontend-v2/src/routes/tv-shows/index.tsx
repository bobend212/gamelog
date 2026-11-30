import { createFileRoute } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { Page, PageHeader } from "@/components/layout/page";
import { Button } from "@/components/ui/button";
import { useOpenAdd } from "@/features/add/add-dialog";
import { ContinueWatching } from "@/features/tv-shows/overview/continue-watching";
import { TVLibraryStats } from "@/features/tv-shows/overview/tv-library-stats";
import { UpToDatePanels } from "@/features/tv-shows/overview/up-to-date";
import { TVSyncDialog } from "@/features/tv-shows/tv-sync-dialog";

export const Route = createFileRoute("/tv-shows/")({
  component: TVShowsOverview,
});

function TVShowsOverview() {
  const openAdd = useOpenAdd();

  return (
    <Page>
      <PageHeader
        eyebrow="TV shows"
        title="Overview"
        actions={
          <>
            <TVSyncDialog />
            <Button size="lg" onClick={() => openAdd("tv")}>
              <Plus aria-hidden />
              Add show
            </Button>
          </>
        }
      />
      <ContinueWatching />
      <TVLibraryStats />
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <UpToDatePanels />
      </div>
    </Page>
  );
}
