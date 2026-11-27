import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import {
  AddButtons,
  AddedActions,
  OwnedActions,
  ResultRow,
  SearchResults,
} from "@/features/add/search-results";
import { GameCover } from "../game-cover";
import { useAddGame, useUndoAdd } from "../mutations";
import { igdbSearchQuery } from "../queries";
import { statusMeta } from "../status";
import { StatusBadge } from "../status-badge";
import type { Game, GameStatus } from "../types";

const addStatuses: GameStatus[] = ["WISHLIST", "PLAYING", "COMPLETED"];

export function GameResults({ query, onClose }: { query: string; onClose: () => void }) {
  const search = useQuery(igdbSearchQuery(query));
  const [added, setAdded] = useState<Record<number, Game>>({});
  const add = useAddGame();
  const undo = useUndoAdd();

  return (
    <SearchResults query={query} search={search} noun="games">
      {(results) =>
        results.map((result) => {
          const addedGame = added[result.externalId];
          return (
            <ResultRow
              key={result.externalId}
              cover={<GameCover game={result} className="w-11 shrink-0 rounded-md" />}
              title={result.title}
              year={result.releaseDate}
            >
              {addedGame ? (
                <AddedActions
                  label={statusMeta[addedGame.status].label}
                  undoing={undo.isPending}
                  onUndo={() =>
                    undo.mutate(addedGame.id, {
                      onSuccess: () =>
                        setAdded(({ [result.externalId]: _removed, ...rest }) => rest),
                    })
                  }
                  open={
                    <Link
                      to="/games/library/$gameId"
                      params={{ gameId: addedGame.id }}
                      onClick={onClose}
                    >
                      Open
                    </Link>
                  }
                />
              ) : result.libraryId != null && result.libraryStatus != null ? (
                <OwnedActions
                  badge={<StatusBadge status={result.libraryStatus} />}
                  open={
                    <Link
                      to="/games/library/$gameId"
                      params={{ gameId: result.libraryId }}
                      onClick={onClose}
                    >
                      Open
                    </Link>
                  }
                />
              ) : (
                <AddButtons
                  title={result.title}
                  disabled={add.isPending}
                  options={addStatuses.map((status) => ({
                    value: status,
                    label: statusMeta[status].label,
                  }))}
                  onAdd={(status) =>
                    add.mutate(
                      { externalId: result.externalId, status },
                      {
                        onSuccess: (game) =>
                          setAdded((prev) => ({ ...prev, [result.externalId]: game })),
                      },
                    )
                  }
                />
              )}
            </ResultRow>
          );
        })
      }
    </SearchResults>
  );
}
