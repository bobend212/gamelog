import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { type ReactNode, useId } from "react";
import { LoadError } from "@/components/load-error";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { formatDate, todayIso } from "@/lib/format";
import { GameCover } from "../game-cover";
import { useQuickUpdate } from "../mutations";
import { wishlistQuery } from "../queries";
import type { Game } from "../types";

const DAY = 86_400_000;

function daysBetween(fromIso: string, toIso: string) {
  return Math.round((Date.parse(toIso) - Date.parse(fromIso)) / DAY);
}

function releaseCountdown(days: number) {
  if (days === 0) return "Today";
  if (days === 1) return "Tomorrow";
  return `in ${days} days`;
}

export function WishlistReleases() {
  const { data, isPending, isError, refetch } = useQuery(wishlistQuery);
  const today = todayIso();
  const games = data?.content ?? [];
  const upcoming = games
    .filter((g) => g.releaseDate != null && g.releaseDate >= today)
    .reverse()
    .slice(0, 5);
  const outNow = games.filter((g) => g.releaseDate != null && g.releaseDate < today).slice(0, 5);

  const body = (content: ReactNode) =>
    isPending ? (
      <Skeleton className="h-48 rounded-xl" />
    ) : isError ? (
      <LoadError onRetry={() => refetch()} />
    ) : (
      content
    );

  return (
    <>
      <Panel title="Coming up" description="Wishlist games by release date">
        {body(
          upcoming.length === 0 ? (
            <Empty>No upcoming releases on your wishlist.</Empty>
          ) : (
            <ul>
              {upcoming.map((game) => (
                <ComingUpRow key={game.id} game={game} today={today} />
              ))}
            </ul>
          ),
        )}
      </Panel>
      <Panel title="Out now" description="Latest releases on your wishlist">
        {body(
          outNow.length === 0 ? (
            <Empty>Nothing on your wishlist has been released yet.</Empty>
          ) : (
            <ul>
              {outNow.map((game) => (
                <OutNowRow key={game.id} game={game} />
              ))}
            </ul>
          ),
        )}
      </Panel>
    </>
  );
}

export function Panel({
  title,
  description,
  children,
}: {
  title: string;
  description: string;
  children: ReactNode;
}) {
  const titleId = useId();
  return (
    <section
      aria-labelledby={titleId}
      className="flex flex-col gap-1 rounded-2xl border bg-card p-5"
    >
      <h2 id={titleId} className="text-xl font-semibold tracking-tight">
        {title}
      </h2>
      <p className="mb-2 text-[13px] text-muted-foreground">{description}</p>
      {children}
    </section>
  );
}

function Empty({ children }: { children: ReactNode }) {
  return <p className="py-6 text-sm text-muted-foreground">{children}</p>;
}

function GameRow({ game, aside }: { game: Game; aside: ReactNode }) {
  return (
    <li className="flex items-center gap-3.5 border-t py-2.5 first:border-t-0">
      <GameCover game={game} className="w-10 shrink-0 rounded-md" />
      <div className="flex min-w-0 flex-1 flex-col gap-0.5">
        <Link
          to="/games/library/$gameId"
          params={{ gameId: game.id }}
          className="truncate text-[14.5px] font-medium hover:underline"
        >
          {game.title}
        </Link>
        <span className="text-[13px] text-muted-foreground">
          {game.releaseDate ? formatDate(game.releaseDate) : "TBA"}
        </span>
      </div>
      {aside}
    </li>
  );
}

function ComingUpRow({ game, today }: { game: Game; today: string }) {
  const days = daysBetween(today, game.releaseDate ?? today);
  return (
    <GameRow
      game={game}
      aside={
        <span
          className={cn(
            "shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold",
            days <= 30 ? "bg-primary/15 text-primary" : "bg-muted text-muted-foreground",
          )}
        >
          {releaseCountdown(days)}
        </span>
      }
    />
  );
}

function OutNowRow({ game }: { game: Game }) {
  const quickUpdate = useQuickUpdate();
  return (
    <GameRow
      game={game}
      aside={
        <Button
          variant="outline"
          size="lg"
          className="shrink-0"
          onClick={() =>
            quickUpdate(game, { status: "PLAYING" }, `${game.title} moved to Playing`, {
              status: "WISHLIST",
            })
          }
        >
          Start playing
        </Button>
      }
    />
  );
}
