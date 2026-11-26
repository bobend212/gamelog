import { useQuery } from "@tanstack/react-query";
import { Gamepad2 } from "lucide-react";
import type { components } from "@/api/schema";
import { LoadError } from "@/components/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { igdbCover, timeAgo } from "@/lib/format";
import { playingGamesQuery } from "./queries";

type Game = components["schemas"]["GameResponse"];

export function NowPlaying() {
  const { data, isPending, isError, refetch } = useQuery(playingGamesQuery);
  const games = data?.content ?? [];

  return (
    <section aria-labelledby="now-playing" className="flex flex-col gap-3">
      <h2 id="now-playing" className="font-heading text-xl font-semibold tracking-tight">
        Now playing
      </h2>
      {isPending ? (
        <Skeleton className="h-40 rounded-2xl lg:w-1/2" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : games.length === 0 ? (
        <p className="rounded-2xl border border-dashed p-5 text-sm text-muted-foreground">
          Nothing in progress. Pick something from your backlog.
        </p>
      ) : (
        <ul className="grid gap-4 lg:grid-cols-2">
          {games.map((game) => (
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
    <article className="flex h-full gap-5 rounded-2xl border bg-card p-4">
      {game.imageUrl ? (
        <img
          src={igdbCover(game.imageUrl)}
          alt=""
          className="aspect-[3/4] w-24 shrink-0 rounded-lg bg-muted object-cover md:w-28"
        />
      ) : (
        <div className="flex aspect-[3/4] w-24 shrink-0 items-center justify-center rounded-lg bg-muted text-muted-foreground md:w-28">
          <Gamepad2 className="size-8" aria-hidden />
        </div>
      )}
      <div className="flex min-w-0 flex-col gap-1.5 py-1">
        <h3 className="font-heading text-lg font-semibold leading-snug tracking-tight md:text-xl">
          {game.title}
        </h3>
        {details && <p className="text-sm text-muted-foreground">{details}</p>}
        {game.updatedAt && (
          <p className="text-[13px] text-muted-foreground">Updated {timeAgo(game.updatedAt)}</p>
        )}
      </div>
    </article>
  );
}
