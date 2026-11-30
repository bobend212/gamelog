import { Link } from "@tanstack/react-router";
import { Heart, Pencil, Star } from "lucide-react";
import { GameCover } from "../game-cover";
import { CoverStatusBadge } from "../status-badge";
import type { Game } from "../types";

export function gameMeta(game: Game) {
  return [
    game.releaseDate ? game.releaseDate.slice(0, 4) : "TBA",
    game.platform,
    game.playTime != null && `${game.playTime} h`,
  ]
    .filter(Boolean)
    .join(" · ");
}

export function GameCard({ game, onEdit }: { game: Game; onEdit: (game: Game) => void }) {
  return (
    <article className="group relative flex min-w-0 flex-col gap-2.5">
      <Link
        to="/games/library/$gameId"
        params={{ gameId: game.id }}
        className="relative block rounded-xl transition-transform duration-200 hover:-translate-y-0.5"
      >
        <GameCover game={game} className="w-full rounded-xl" />
        <CoverStatusBadge status={game.status} />
        <span className="sr-only">{game.title}</span>
      </Link>
      <button
        type="button"
        onClick={() => onEdit(game)}
        aria-label={`Edit ${game.title}`}
        className="absolute top-1.5 right-1.5 flex size-10 cursor-pointer items-center justify-center rounded-lg bg-black/75 text-white opacity-0 outline-ring transition-opacity group-focus-within:opacity-100 group-hover:opacity-100 focus-visible:outline-2 pointer-coarse:opacity-100"
      >
        <Pencil className="size-4" aria-hidden />
      </button>
      <div className="flex min-w-0 flex-col gap-1">
        <div className="flex items-start gap-1.5">
          <h3 className="line-clamp-2 min-w-0 flex-1 text-[14.5px] leading-snug font-semibold">
            {game.title}
          </h3>
          {game.favorite && (
            <Heart
              className="mt-0.5 size-4 shrink-0 fill-status-wishlist text-status-wishlist"
              aria-label="Favorite"
            />
          )}
        </div>
        <div className="flex items-center gap-2 text-[12.5px] text-muted-foreground">
          <span className="truncate">{gameMeta(game)}</span>
          {game.rating != null && (
            <span className="ml-auto flex shrink-0 items-center gap-1 font-semibold text-rating">
              <Star className="size-3.5 fill-rating" aria-hidden />
              {game.rating.toFixed(1)}
            </span>
          )}
        </div>
      </div>
    </article>
  );
}
