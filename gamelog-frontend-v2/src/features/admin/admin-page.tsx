import { useQuery } from "@tanstack/react-query";
import { Ban, Film, Gamepad2, type LucideIcon, ShieldCheck, Tv, UserCheck } from "lucide-react";
import type { ReactNode } from "react";
import { toast } from "sonner";
import { Page, PageHeader } from "@/components/layout/page";
import { LoadError } from "@/components/load-error";
import { Panel } from "@/components/panel";
import { Button } from "@/components/ui/button";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { currentUserQuery } from "@/features/auth/queries";
import { GameSyncDialog } from "@/features/games/game-sync-dialog";
import { MovieSyncDialog } from "@/features/movies/movie-sync-dialog";
import { TVSyncDialog } from "@/features/tv-shows/tv-sync-dialog";
import { formatDate, timeAgo } from "@/lib/format";
import { type AdminUser, type Role, usersQuery, useUpdateAccess } from "./queries";
import { AddUserDialog, DeleteUserDialog, roleLabels, SetPasswordDialog } from "./user-dialogs";

export function AdminPage() {
  return (
    <Page>
      <PageHeader eyebrow="Admin" title="Users and sync" actions={<AddUserDialog />} />
      <Users />
      <SyncPanel />
    </Page>
  );
}

function Users() {
  const users = useQuery(usersQuery);
  const { data: me } = useQuery(currentUserQuery);

  return (
    <Panel title="Users" description="Every account has its own library and streaming services.">
      {users.isPending ? (
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3">
          <Skeleton className="h-52 rounded-xl" />
          <Skeleton className="h-52 rounded-xl" />
        </div>
      ) : users.isError ? (
        <LoadError onRetry={() => users.refetch()} />
      ) : (
        <ul className="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3">
          {users.data.map((user) => (
            <UserCard key={user.id} user={user} isMe={user.id === me?.id} />
          ))}
        </ul>
      )}
    </Panel>
  );
}

function UserCard({ user, isMe }: { user: AdminUser; isMe: boolean }) {
  return (
    <li
      aria-label={user.username}
      className="flex min-w-0 flex-col gap-4 rounded-xl border bg-background/40 p-4"
    >
      <div className="flex items-center gap-3">
        <span
          aria-hidden
          className="flex size-10 shrink-0 items-center justify-center rounded-full bg-primary/15 font-semibold text-primary uppercase"
        >
          {user.username.charAt(0)}
        </span>
        <div className="min-w-0 flex-1">
          <p className="flex items-center gap-2 font-semibold">
            <span className="truncate">{user.username}</span>
            {isMe && <Tag>You</Tag>}
          </p>
          <p className="text-[13px] text-muted-foreground">
            {roleLabels[user.role]}
            {user.enabled ? "" : " · Blocked"}
          </p>
        </div>
        {user.role === "ADMIN" && <ShieldCheck className="size-5 text-primary" aria-hidden />}
        {!user.enabled && <Ban className="size-5 text-destructive" aria-hidden />}
      </div>
      <dl className="grid grid-cols-3 gap-2 rounded-lg border bg-card/60 py-2.5 text-center">
        <Count label="Games" value={user.games} />
        <Count label="TV shows" value={user.tvShows} />
        <Count label="Movies" value={user.movies} />
      </dl>
      <p className="text-xs text-muted-foreground">
        Joined {formatDate(user.createdAt)} ·{" "}
        {user.lastLoginAt ? `last login ${timeAgo(user.lastLoginAt)}` : "never logged in"}
      </p>
      {isMe ? (
        <p className="text-xs text-muted-foreground">
          You cannot change your own role, block or delete yourself.
        </p>
      ) : (
        <UserActions user={user} />
      )}
    </li>
  );
}

function UserActions({ user }: { user: AdminUser }) {
  const updateAccess = useUpdateAccess();
  const pending = updateAccess.isPending;

  const update = (role: Role, enabled: boolean, message: string) =>
    updateAccess.mutate(
      { id: user.id, role, enabled },
      {
        onSuccess: () => toast.success(message),
        onError: (error) => toast.error(error.message),
      },
    );

  return (
    <div className="flex flex-wrap items-center gap-2">
      <Select
        value={user.role}
        disabled={pending}
        onValueChange={(value) => {
          const role = value as Role;
          update(role, user.enabled, `${user.username} is now ${roleLabels[role].toLowerCase()}`);
        }}
      >
        <SelectTrigger aria-label={`Role of ${user.username}`} className="h-8 min-w-28">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          <SelectItem value="USER">{roleLabels.USER}</SelectItem>
          <SelectItem value="ADMIN">{roleLabels.ADMIN}</SelectItem>
        </SelectContent>
      </Select>
      <Button
        variant="outline"
        disabled={pending}
        onClick={() =>
          update(
            user.role,
            !user.enabled,
            user.enabled ? `${user.username} is blocked` : `${user.username} is unblocked`,
          )
        }
      >
        {user.enabled ? <Ban aria-hidden /> : <UserCheck aria-hidden />}
        {user.enabled ? "Block" : "Unblock"}
      </Button>
      <SetPasswordDialog user={user} />
      <DeleteUserDialog user={user} />
    </div>
  );
}

function Count({ label, value }: { label: string; value: number }) {
  return (
    <div className="flex flex-col-reverse">
      <dt className="text-[11.5px] text-muted-foreground">{label}</dt>
      <dd className="text-lg font-semibold tabular-nums">{value}</dd>
    </div>
  );
}

function Tag({ children }: { children: ReactNode }) {
  return (
    <span className="rounded-full border px-2 py-0.5 text-[11px] font-semibold text-muted-foreground">
      {children}
    </span>
  );
}

function SyncPanel() {
  return (
    <Panel
      title="Sync"
      description="Refreshes data from IGDB and TMDB in the libraries of all users. Progress, ratings and notes stay as they are."
    >
      <ul className="flex flex-col divide-y">
        <SyncRow icon={Gamepad2} title="Games" source="IGDB">
          <GameSyncDialog />
        </SyncRow>
        <SyncRow icon={Tv} title="TV shows" source="TMDB">
          <TVSyncDialog />
        </SyncRow>
        <SyncRow icon={Film} title="Movies" source="TMDB">
          <MovieSyncDialog />
        </SyncRow>
      </ul>
    </Panel>
  );
}

function SyncRow({
  icon: Icon,
  title,
  source,
  children,
}: {
  icon: LucideIcon;
  title: string;
  source: string;
  children: ReactNode;
}) {
  return (
    <li className="flex items-center gap-3 py-3 first:pt-1 last:pb-0">
      <Icon className="size-5 text-muted-foreground" aria-hidden />
      <div className="min-w-0 flex-1">
        <p className="font-medium">{title}</p>
        <p className="text-[13px] text-muted-foreground">From {source}</p>
      </div>
      {children}
    </li>
  );
}
