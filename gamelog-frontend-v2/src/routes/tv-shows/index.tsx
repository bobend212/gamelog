import { useQuery } from "@tanstack/react-query";
import { createFileRoute } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { EmptyLibrary } from "@/components/empty-library";
import { Page, PageHeader } from "@/components/layout/page";
import { Button } from "@/components/ui/button";
import { useOpenAdd } from "@/features/add/add-dialog";
import { ContinueWatching } from "@/features/tv-shows/overview/continue-watching";
import { TVLibraryStats } from "@/features/tv-shows/overview/tv-library-stats";
import { UpToDatePanels } from "@/features/tv-shows/overview/up-to-date";
import { tvStatsQuery } from "@/features/tv-shows/queries";

export const Route = createFileRoute("/tv-shows/")({
  component: TVShowsOverview,
});

function TVShowsOverview() {
  const openAdd = useOpenAdd();
  const stats = useQuery(tvStatsQuery());

  return (
    <Page>
      <PageHeader
        eyebrow="TV shows"
        title="Overview"
        actions={
          <Button size="lg" onClick={() => openAdd("tv")}>
            <Plus aria-hidden />
            Add show
          </Button>
        }
      />
      {stats.data?.total === 0 ? (
        <EmptyLibrary library="tv" />
      ) : (
        <>
          <ContinueWatching />
          <TVLibraryStats />
          <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
            <UpToDatePanels />
          </div>
        </>
      )}
    </Page>
  );
}
