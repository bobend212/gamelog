import { createRootRoute } from "@tanstack/react-router";
import { AppShell } from "@/components/layout/app-shell";
import { NotMigrated } from "@/components/layout/page";

export const Route = createRootRoute({
  component: AppShell,
  notFoundComponent: () => <NotMigrated title="Page not found" />,
});
