import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { LogOut, ShieldCheck, UserRound } from "lucide-react";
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
    <div className="flex items-center gap-1 rounded-xl border bg-card/60 p-1.5">
      <Link
        to="/account"
        className="flex min-w-0 flex-1 items-center gap-2.5 rounded-lg px-1.5 py-1 hover:bg-accent data-[status=active]:bg-accent"
      >
        <Avatar username={user.username} className="size-7 text-[13px]" />
        <span className="min-w-0 truncate text-[13.5px] font-medium">{user.username}</span>
      </Link>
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
        <Button variant="ghost" size="icon-lg" aria-label="Account menu">
          <Avatar username={user.username} className="size-7 text-[13px]" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-48">
        <DropdownMenuLabel className="truncate">{user.username}</DropdownMenuLabel>
        <DropdownMenuSeparator />
        <DropdownMenuItem asChild>
          <Link to="/account">
            <UserRound aria-hidden />
            Account
          </Link>
        </DropdownMenuItem>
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
