import { useRouterState } from "@tanstack/react-router";
import { cn } from "cn";
import { Search } from "lucide-react";
import { createContext, type ReactNode, useCallback, useContext, useEffect, useState } from "react";
import { Dialog, DialogContent, DialogDescription, DialogTitle } from "@/components/ui/dialog";
import { GameResults } from "@/features/games/add/game-results";
import { MovieResults } from "@/features/movies/add/movie-results";
import { TVResults } from "@/features/tv-shows/add/tv-results";
import { useDebouncedValue } from "@/lib/use-debounced-value";

export type AddScope = "games" | "tv" | "movies";

const scopes: Record<AddScope, { label: string; source: string; placeholder: string }> = {
  games: { label: "Games", source: "IGDB", placeholder: "Search IGDB for a game" },
  tv: { label: "TV shows", source: "TMDB", placeholder: "Search TMDB for a TV show" },
  movies: { label: "Movies", source: "TMDB", placeholder: "Search TMDB for a movie" },
};

function scopeOf(pathname: string): AddScope {
  if (pathname.startsWith("/tv-shows")) return "tv";
  if (pathname.startsWith("/movies")) return "movies";
  return "games";
}

const OpenAddContext = createContext<(scope?: AddScope) => void>(() => {});

export function useOpenAdd() {
  return useContext(OpenAddContext);
}

export function AddProvider({ children }: { children: ReactNode }) {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const sectionScope = scopeOf(pathname);
  const [openScope, setOpenScope] = useState<AddScope | null>(null);
  const open = useCallback(
    (scope?: AddScope) => setOpenScope(scope ?? sectionScope),
    [sectionScope],
  );

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        open();
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open]);

  return (
    <OpenAddContext.Provider value={open}>
      {children}
      <Dialog open={openScope !== null} onOpenChange={(isOpen) => !isOpen && setOpenScope(null)}>
        <DialogContent
          showCloseButton={false}
          className="top-[8vh] translate-y-0 gap-0 overflow-hidden p-0 sm:max-w-2xl"
        >
          {openScope && <AddSearch initialScope={openScope} onClose={() => setOpenScope(null)} />}
        </DialogContent>
      </Dialog>
    </OpenAddContext.Provider>
  );
}

function AddSearch({ initialScope, onClose }: { initialScope: AddScope; onClose: () => void }) {
  const [scope, setScope] = useState(initialScope);
  const [text, setText] = useState("");
  const query = useDebouncedValue(text.trim(), 300);
  const current = scopes[scope];

  return (
    <>
      <DialogTitle className="sr-only">Add to your library</DialogTitle>
      <DialogDescription className="sr-only">
        Search IGDB for games or TMDB for TV shows and movies and add them to your library.
      </DialogDescription>
      <div className="flex items-center gap-3 border-b px-4">
        <Search className="size-5 shrink-0 text-muted-foreground" aria-hidden />
        <input
          type="search"
          aria-label={`Search ${current.source}`}
          placeholder={current.placeholder}
          className="h-14 min-w-0 flex-1 bg-transparent text-base outline-none placeholder:text-muted-foreground"
          value={text}
          onChange={(e) => setText(e.target.value)}
        />
        <kbd className="hidden rounded-md border px-1.5 py-0.5 text-[11px] text-muted-foreground sm:block">
          Esc
        </kbd>
      </div>
      <fieldset aria-label="Search in" className="flex min-w-0 gap-1 px-3 pt-3">
        {(Object.keys(scopes) as AddScope[]).map((key) => (
          <button
            key={key}
            type="button"
            aria-pressed={scope === key}
            onClick={() => setScope(key)}
            className={cn(
              "min-h-9 cursor-pointer rounded-lg px-3 text-[13.5px] font-semibold outline-ring focus-visible:outline-2 pointer-coarse:min-h-11",
              scope === key
                ? "bg-accent text-foreground"
                : "text-muted-foreground hover:text-foreground",
            )}
          >
            {scopes[key].label}
          </button>
        ))}
      </fieldset>
      <div className="max-h-[65vh] overflow-y-auto p-2">
        {query.length < 2 ? (
          <p className="px-3 py-8 text-center text-sm text-muted-foreground">
            Type at least two letters to search {current.source}.
          </p>
        ) : scope === "games" ? (
          <GameResults query={query} onClose={onClose} />
        ) : scope === "tv" ? (
          <TVResults query={query} onClose={onClose} />
        ) : (
          <MovieResults query={query} onClose={onClose} />
        )}
      </div>
    </>
  );
}
