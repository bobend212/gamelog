import { cn } from "cn";
import { Gamepad2 } from "lucide-react";
import { igdbCover } from "@/lib/format";
import type { Game } from "./types";

export function GameCover({
  game,
  className,
}: {
  game: Pick<Game, "imageUrl">;
  className?: string;
}) {
  if (!game.imageUrl) {
    return (
      <div
        className={cn(
          "flex aspect-[3/4] items-center justify-center rounded-lg bg-muted text-muted-foreground",
          className,
        )}
      >
        <Gamepad2 className="size-1/3" aria-hidden />
      </div>
    );
  }

  return (
    <img
      src={igdbCover(game.imageUrl)}
      alt=""
      loading="lazy"
      decoding="async"
      className={cn("aspect-[3/4] rounded-lg bg-muted object-cover", className)}
    />
  );
}
