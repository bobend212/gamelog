import { createFileRoute, Outlet } from "@tanstack/react-router";
import { SectionNav } from "@/components/layout/section-nav";

export const Route = createFileRoute("/games")({
  component: GamesLayout,
});

function GamesLayout() {
  return (
    <>
      <SectionNav label="Games" overview="/games" library="/games/library" />
      <Outlet />
    </>
  );
}
