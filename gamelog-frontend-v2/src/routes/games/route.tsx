import { createFileRoute, Link, Outlet } from "@tanstack/react-router";

export const Route = createFileRoute("/games")({
  component: GamesLayout,
});

function GamesLayout() {
  return (
    <>
      <nav aria-label="Games" className="flex gap-1 border-b border-sidebar-border px-3 md:hidden">
        <Link
          to="/games"
          activeOptions={{ exact: true }}
          className="flex min-h-11 items-center border-b-2 border-transparent px-3 text-sm font-medium text-muted-foreground data-[status=active]:border-primary data-[status=active]:text-foreground"
        >
          Overview
        </Link>
        <Link
          to="/games/library"
          className="flex min-h-11 items-center border-b-2 border-transparent px-3 text-sm font-medium text-muted-foreground data-[status=active]:border-primary data-[status=active]:text-foreground"
        >
          Library
        </Link>
      </nav>
      <Outlet />
    </>
  );
}
