import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { LoadError } from "@/components/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { timeAgo } from "@/lib/format";
import { GameCover } from "../game-cover";
import { playingGamesQuery } from "../queries";
import type { Game } from "../types";

export function NowPlaying() {
  const { data, isPending, isError, refetch } = useQuery(playingGamesQuery);

  return (
    <section aria-labelledby="now-playing" className="flex flex-col gap-3">
      <h2 id="now-playing" className="text-xl font-semibold tracking-tight">
        Now playing
      </h2>
      {isPending ? (
        <Skeleton className="h-40 rounded-2xl lg:w-1/2" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : data.content.length === 0 ? (
        <p className="rounded-2xl border border-dashed p-5 text-sm text-muted-foreground">
          Nothing in progress. Pick something from your wishlist.
        </p>
      ) : (
        <ul className="grid grid-cols-1 gap-4 lg:grid-cols-2">
          {data.content.map((game) => (
            <li key={game.id}>
              <PlayingCard game={game} />
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function PlayingCard({ game }: { game: Game }) {
  const details = [game.platform, game.playTime != null && `${game.playTime} h played`]
    .filter(Boolean)
    .join(" · ");

  return (
    <Link
      to="/games/library/$gameId"
      params={{ gameId: game.id }}
      className="flex h-full gap-5 rounded-2xl border bg-card p-4 transition-colors hover:border-muted-foreground/40"
    >
      <GameCover game={game} className="w-24 shrink-0 md:w-28" />
      <div className="flex min-w-0 flex-col gap-1.5 py-1">
        <h3 className="text-lg leading-snug font-semibold tracking-tight md:text-xl">
          {game.title}
        </h3>
        {details && <p className="text-sm text-muted-foreground">{details}</p>}
        <p className="text-[13px] text-muted-foreground">Updated {timeAgo(game.updatedAt)}</p>
      </div>
    </Link>
  );
}
