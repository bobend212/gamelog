import { createFileRoute, notFound } from "@tanstack/react-router";
import { GameDetailsPage } from "@/features/games/details/game-details-page";

export const Route = createFileRoute("/games/library_/$gameId")({
  params: {
    parse: ({ gameId }) => {
      const id = Number(gameId);
      if (!Number.isInteger(id)) throw notFound();
      return { gameId: id };
    },
    stringify: ({ gameId }) => ({ gameId: String(gameId) }),
  },
  component: GameRoute,
});

function GameRoute() {
  const { gameId } = Route.useParams();
  return <GameDetailsPage id={gameId} />;
}
