import { createFileRoute, Outlet } from "@tanstack/react-router";
import { SectionNav } from "@/components/layout/section-nav";

export const Route = createFileRoute("/tv-shows")({
  component: TVShowsLayout,
});

function TVShowsLayout() {
  return (
    <>
      <SectionNav label="TV shows" overview="/tv-shows" library="/tv-shows/library" />
      <Outlet />
    </>
  );
}
