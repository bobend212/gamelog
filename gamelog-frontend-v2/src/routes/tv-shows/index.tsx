import { createFileRoute, redirect } from "@tanstack/react-router";

export const Route = createFileRoute("/tv-shows/")({
  beforeLoad: () => {
    throw redirect({ to: "/tv-shows/library" });
  },
});
