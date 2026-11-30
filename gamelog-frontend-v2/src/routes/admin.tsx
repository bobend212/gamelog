import { createFileRoute, redirect } from "@tanstack/react-router";
import { AdminPage } from "@/features/admin/admin-page";
import { currentUserQuery } from "@/features/auth/queries";

export const Route = createFileRoute("/admin")({
  beforeLoad: async ({ context }) => {
    const user = await context.queryClient.ensureQueryData(currentUserQuery);
    if (user?.role !== "ADMIN") {
      throw redirect({ to: "/" });
    }
  },
  component: AdminPage,
});
