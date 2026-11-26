import { createFileRoute } from "@tanstack/react-router";
import { NotMigrated } from "@/components/layout/page";

export const Route = createFileRoute("/movies/")({
  component: () => <NotMigrated title="Movies" />,
});
