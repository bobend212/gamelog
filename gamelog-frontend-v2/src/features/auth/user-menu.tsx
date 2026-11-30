import { useQuery } from "@tanstack/react-query";
import { LogOut } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { currentUserQuery, useLogout } from "./queries";

function useLogoutAction() {
  const logout = useLogout();
  return () =>
    logout.mutate(undefined, { onError: () => toast.error("Could not log out. Try again.") });
}

export function SidebarUser() {
  const { data: user } = useQuery(currentUserQuery);
  const logout = useLogoutAction();

  if (!user) {
    return null;
  }

  return (
    <div className="flex items-center gap-2.5 rounded-xl border bg-card/60 py-2 pr-1.5 pl-3">
      <span
        aria-hidden
        className="flex size-7 shrink-0 items-center justify-center rounded-full bg-primary/15 text-[13px] font-semibold text-primary uppercase"
      >
        {user.username.charAt(0)}
      </span>
      <span className="min-w-0 flex-1 truncate text-[13.5px] font-medium">{user.username}</span>
      <Button variant="ghost" size="icon" aria-label="Log out" title="Log out" onClick={logout}>
        <LogOut aria-hidden />
      </Button>
    </div>
  );
}

export function HeaderLogout() {
  const logout = useLogoutAction();

  return (
    <Button variant="ghost" size="icon-lg" aria-label="Log out" onClick={logout}>
      <LogOut aria-hidden />
    </Button>
  );
}
