import { Link } from "@tanstack/react-router";
import { Pencil } from "lucide-react";
import { Button } from "@/components/ui/button";
import { formatDate } from "@/lib/format";
import { GameCover } from "../game-cover";
import { StatusBadge } from "../status-badge";
import type { Game } from "../types";

export function GameTable({ games, onEdit }: { games: Game[]; onEdit: (game: Game) => void }) {
  return (
    <div className="overflow-x-auto rounded-2xl border bg-card">
      <table className="w-full text-left text-sm">
        <thead className="border-b text-[11.5px] tracking-wide text-muted-foreground uppercase">
          <tr>
            <th scope="col" className="w-14 py-2.5 pl-4">
              <span className="sr-only">Cover</span>
            </th>
            <th scope="col" className="px-3 py-2.5 font-semibold">
              Title
            </th>
            <th scope="col" className="px-3 py-2.5 font-semibold">
              Status
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold md:table-cell">
              Platform
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold sm:table-cell">
              Rating
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold md:table-cell">
              Time
            </th>
            <th scope="col" className="hidden px-3 py-2.5 font-semibold lg:table-cell">
              Completed
            </th>
            <th scope="col" className="w-14 pr-3">
              <span className="sr-only">Actions</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {games.map((game) => (
            <tr key={game.id} className="border-b last:border-b-0 hover:bg-accent/40">
              <td className="py-2 pl-4">
                <GameCover game={game} className="w-9 rounded-md" />
              </td>
              <td className="px-3 py-2">
                <Link
                  to="/games/library/$gameId"
                  params={{ gameId: game.id }}
                  className="font-semibold hover:underline"
                >
                  {game.title}
                </Link>
                <div className="text-[12.5px] text-muted-foreground">
                  {game.releaseDate ? game.releaseDate.slice(0, 4) : "TBA"}
                </div>
              </td>
              <td className="px-3 py-2">
                <StatusBadge status={game.status} />
              </td>
              <td className="hidden px-3 py-2 text-muted-foreground md:table-cell">
                {game.platform ?? "-"}
              </td>
              <td className="hidden px-3 py-2 font-semibold text-rating sm:table-cell">
                {game.rating != null ? game.rating.toFixed(1) : ""}
              </td>
              <td className="hidden px-3 py-2 text-muted-foreground md:table-cell">
                {game.playTime != null ? `${game.playTime} h` : "-"}
              </td>
              <td className="hidden px-3 py-2 text-muted-foreground lg:table-cell">
                {game.completedAt ? formatDate(game.completedAt) : "-"}
              </td>
              <td className="pr-3">
                <Button
                  variant="ghost"
                  size="icon-lg"
                  aria-label={`Edit ${game.title}`}
                  onClick={() => onEdit(game)}
                >
                  <Pencil aria-hidden />
                </Button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
