import { createRootRouteWithContext, Outlet, redirect, useMatch } from "@tanstack/react-router";
import { AppShell } from "@/components/layout/app-shell";
import { NotMigrated } from "@/components/layout/page";
import { currentUserQuery } from "@/features/auth/queries";
import type { RouterContext } from "@/router";

export const Route = createRootRouteWithContext<RouterContext>()({
  beforeLoad: async ({ context, location }) => {
    if (location.pathname === "/login") {
      return;
    }
    const user = await context.queryClient.ensureQueryData(currentUserQuery);
    if (!user) {
      throw redirect({ to: "/login", search: { redirect: location.href } });
    }
  },
  component: RootLayout,
  notFoundComponent: () => <NotMigrated title="Page not found" />,
});

function RootLayout() {
  const loginPage = useMatch({ from: "/login", shouldThrow: false });
  return loginPage ? <Outlet /> : <AppShell />;
}
