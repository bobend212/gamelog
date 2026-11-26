import { createFileRoute } from "@tanstack/react-router";
import { Page, PageHeader } from "@/components/layout/page";
import { LibraryStats } from "@/features/games/library-stats";
import { NowPlaying } from "@/features/games/now-playing";

export const Route = createFileRoute("/games/")({
  component: GamesOverview,
});

function GamesOverview() {
  return (
    <Page>
      <PageHeader eyebrow="Games" title="Overview" />
      <NowPlaying />
      <LibraryStats />
    </Page>
  );
}
