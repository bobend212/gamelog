import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { Check, Search } from "lucide-react";
import { createContext, type ReactNode, useCallback, useContext, useEffect, useState } from "react";
import type { components } from "@/api/schema";
import { LoadError } from "@/components/load-error";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogTitle } from "@/components/ui/dialog";
import { Skeleton } from "@/components/ui/skeleton";
import { useDebouncedValue } from "@/lib/use-debounced-value";
import { GameCover } from "../game-cover";
import { useAddGame, useUndoAdd } from "../mutations";
import { igdbSearchQuery } from "../queries";
import { statusMeta } from "../status";
import { StatusBadge } from "../status-badge";
import type { Game, GameStatus } from "../types";

type SearchResult = components["schemas"]["GameSearchResponse"];

const OpenAddGameContext = createContext<() => void>(() => {});

export function useOpenAddGame() {
  return useContext(OpenAddGameContext);
}

export function AddGameProvider({ children }: { children: ReactNode }) {
  const [open, setOpen] = useState(false);
  const openDialog = useCallback(() => setOpen(true), []);

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setOpen(true);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);

  return (
    <OpenAddGameContext.Provider value={openDialog}>
      {children}
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent
          showCloseButton={false}
          className="top-[8vh] translate-y-0 gap-0 overflow-hidden p-0 sm:max-w-2xl"
        >
          {open && <AddGameSearch onClose={() => setOpen(false)} />}
        </DialogContent>
      </Dialog>
    </OpenAddGameContext.Provider>
  );
}

function AddGameSearch({ onClose }: { onClose: () => void }) {
  const [text, setText] = useState("");
  const query = useDebouncedValue(text.trim(), 300);
  const search = useQuery(igdbSearchQuery(query));
  const [added, setAdded] = useState<Record<number, Game>>({});

  return (
    <>
      <DialogTitle className="sr-only">Add a game</DialogTitle>
      <DialogDescription className="sr-only">
        Search IGDB and add games to your library.
      </DialogDescription>
      <div className="flex items-center gap-3 border-b px-4">
        <Search className="size-5 shrink-0 text-muted-foreground" aria-hidden />
        <input
          type="search"
          aria-label="Search IGDB"
          placeholder="Search IGDB for a game"
          className="h-14 min-w-0 flex-1 bg-transparent text-base outline-none placeholder:text-muted-foreground"
          value={text}
          onChange={(e) => setText(e.target.value)}
        />
        <kbd className="hidden rounded-md border px-1.5 py-0.5 text-[11px] text-muted-foreground sm:block">
          Esc
        </kbd>
      </div>
      <div className="max-h-[65vh] overflow-y-auto p-2">
        {query.length < 2 ? (
          <p className="px-3 py-8 text-center text-sm text-muted-foreground">
            Type at least two letters to search IGDB.
          </p>
        ) : search.isPending ? (
          <div className="flex flex-col gap-2 p-1">
            <Skeleton className="h-16 rounded-xl" />
            <Skeleton className="h-16 rounded-xl" />
            <Skeleton className="h-16 rounded-xl" />
          </div>
        ) : search.isError ? (
          <div className="p-2">
            <LoadError onRetry={() => search.refetch()} />
          </div>
        ) : search.data.length === 0 ? (
          <div className="px-3 py-8 text-center">
            <p className="font-semibold">No games found for "{query}"</p>
            <p className="text-sm text-muted-foreground">
              Check the spelling or try the original title.
            </p>
          </div>
        ) : (
          <ul aria-label="Results" className="flex flex-col gap-1">
            {search.data.map((result) => (
              <ResultRow
                key={result.externalId}
                result={result}
                added={added[result.externalId]}
                onAdded={(game) => setAdded((prev) => ({ ...prev, [result.externalId]: game }))}
                onUndone={() => setAdded(({ [result.externalId]: _removed, ...rest }) => rest)}
                onClose={onClose}
              />
            ))}
          </ul>
        )}
      </div>
    </>
  );
}

const addStatuses: GameStatus[] = ["WISHLIST", "PLAYING", "COMPLETED"];

function ResultRow({
  result,
  added,
  onAdded,
  onUndone,
  onClose,
}: {
  result: SearchResult;
  added?: Game;
  onAdded: (game: Game) => void;
  onUndone: () => void;
  onClose: () => void;
}) {
  const add = useAddGame();
  const undo = useUndoAdd();

  return (
    <li className="flex flex-wrap items-center gap-x-3 gap-y-2 rounded-xl p-2.5 hover:bg-accent/40">
      <GameCover game={result} className="w-11 shrink-0 rounded-md" />
      <div className="min-w-0 flex-1 basis-40">
        <p className="font-semibold leading-snug">{result.title}</p>
        <p className="text-[13px] text-muted-foreground">
          {result.releaseDate ? result.releaseDate.slice(0, 4) : "TBA"}
        </p>
      </div>
      {added ? (
        <div className="ml-auto flex items-center gap-1">
          <span className="flex items-center gap-1.5 text-[13px] font-semibold text-status-completed">
            <Check className="size-4" aria-hidden />
            Added to {statusMeta[added.status].label}
          </span>
          <Button variant="ghost" size="lg" asChild>
            <Link to="/games/library/$gameId" params={{ gameId: added.id }} onClick={onClose}>
              Open
            </Link>
          </Button>
          <Button
            variant="ghost"
            size="lg"
            disabled={undo.isPending}
            onClick={() => undo.mutate(added.id, { onSuccess: onUndone })}
          >
            Undo
          </Button>
        </div>
      ) : result.libraryId != null && result.libraryStatus != null ? (
        <div className="ml-auto flex items-center gap-2">
          <StatusBadge status={result.libraryStatus} />
          <Button variant="ghost" size="lg" asChild>
            <Link
              to="/games/library/$gameId"
              params={{ gameId: result.libraryId }}
              onClick={onClose}
            >
              Open
            </Link>
          </Button>
        </div>
      ) : (
        <fieldset aria-label={`Add ${result.title} as`} className="min-w-0 ml-auto flex gap-1.5">
          {addStatuses.map((status) => (
            <Button
              key={status}
              variant={status === "WISHLIST" ? "default" : "outline"}
              size="lg"
              disabled={add.isPending}
              onClick={() =>
                add.mutate({ externalId: result.externalId, status }, { onSuccess: onAdded })
              }
            >
              {statusMeta[status].label}
            </Button>
          ))}
        </fieldset>
      )}
    </li>
  );
}
