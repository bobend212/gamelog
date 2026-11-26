import { createFileRoute } from "@tanstack/react-router";
import { NotMigrated } from "@/components/layout/page";

export const Route = createFileRoute("/tv-shows/")({
  component: () => <NotMigrated title="TV shows" />,
});
