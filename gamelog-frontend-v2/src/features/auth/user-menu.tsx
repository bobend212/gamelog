import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { LogOut, ShieldCheck } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { currentUserQuery, useLogout } from "./queries";

function useLogoutAction() {
  const logout = useLogout();
  return () =>
    logout.mutate(undefined, { onError: () => toast.error("Could not log out. Try again.") });
}

function Avatar({ username, className }: { username: string; className: string }) {
  return (
    <span
      aria-hidden
      className={`flex shrink-0 items-center justify-center rounded-full bg-primary/15 font-semibold text-primary uppercase ${className}`}
    >
      {username.charAt(0)}
    </span>
  );
}

export function SidebarUser() {
  const { data: user } = useQuery(currentUserQuery);
  const logout = useLogoutAction();

  if (!user) {
    return null;
  }

  return (
    <div className="flex items-center gap-2.5 rounded-xl border bg-card/60 py-2 pr-1.5 pl-3">
      <Avatar username={user.username} className="size-7 text-[13px]" />
      <span className="min-w-0 flex-1 truncate text-[13.5px] font-medium">{user.username}</span>
      <Button variant="ghost" size="icon" aria-label="Log out" title="Log out" onClick={logout}>
        <LogOut aria-hidden />
      </Button>
    </div>
  );
}

export function HeaderUserMenu() {
  const { data: user } = useQuery(currentUserQuery);
  const logout = useLogoutAction();

  if (!user) {
    return null;
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon-lg" aria-label="Account">
          <Avatar username={user.username} className="size-7 text-[13px]" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-48">
        <DropdownMenuLabel className="truncate">{user.username}</DropdownMenuLabel>
        <DropdownMenuSeparator />
        {user.role === "ADMIN" && (
          <DropdownMenuItem asChild>
            <Link to="/admin">
              <ShieldCheck aria-hidden />
              Admin
            </Link>
          </DropdownMenuItem>
        )}
        <DropdownMenuItem onSelect={logout}>
          <LogOut aria-hidden />
          Log out
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
