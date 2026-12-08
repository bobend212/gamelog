import { useInfiniteQuery, useQuery, useQueryClient } from "@tanstack/react-query";
import { createFileRoute } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { useState } from "react";
import { EmptyLibrary } from "@/components/empty-library";
import { Page, PageHeader } from "@/components/layout/page";
import {
  defaultSortDir,
  listView,
  SortControl,
  type SortDir,
  sortDir,
  sortKey,
  ViewToggle,
} from "@/components/library-controls";
import { LoadError } from "@/components/load-error";
import { SearchBox } from "@/components/search-box";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useOpenAdd } from "@/features/add/add-dialog";
import { EditGameSheet } from "@/features/games/edit-game-sheet";
import { GameCard } from "@/features/games/library/game-card";
import { GameTable } from "@/features/games/library/game-table";
import {
  type LibrarySort,
  StatusFilter,
  sortLabels,
} from "@/features/games/library/library-toolbar";
import { useRemoveGame } from "@/features/games/mutations";
import { gamesDashboardQuery, libraryQuery } from "@/features/games/queries";
import { isGameStatus, statusMeta } from "@/features/games/status";
import type { Game, GameStatus } from "@/features/games/types";

type LibrarySearch = {
  status?: GameStatus;
  q?: string;
  sort?: LibrarySort;
  dir?: SortDir;
  view?: "list";
};

export const Route = createFileRoute("/games/library")({
  validateSearch: (search: Record<string, unknown>): LibrarySearch => ({
    status: isGameStatus(search.status) ? search.status : undefined,
    q: typeof search.q === "string" && search.q !== "" ? search.q : undefined,
    sort: sortKey(sortLabels, search.sort),
    dir: sortDir(search.dir),
    view: listView(search.view),
  }),
  component: LibraryPage,
});

function LibraryPage() {
  const search = Route.useSearch();
  const navigate = Route.useNavigate();
  const queryClient = useQueryClient();
  const removeGame = useRemoveGame();
  const openAdd = useOpenAdd();
  const [editing, setEditing] = useState<Game | null>(null);

  const sort = search.sort ?? "UPDATED_AT";
  const filters = {
    status: search.status ?? ("ALL" as const),
    q: search.q ?? "",
    sort,
    dir: search.dir ?? defaultSortDir(sort),
  };
  const view = search.view ?? "grid";

  const library = useInfiniteQuery(libraryQuery(filters));
  const stats = useQuery(gamesDashboardQuery);
  const games = library.data?.pages.flatMap((page) => page.content) ?? [];
  const total = library.data?.pages[0]?.totalElements ?? 0;

  const setSearch = (patch: LibrarySearch) =>
    navigate({ search: (prev) => ({ ...prev, ...patch }), replace: true });

  const closeEditor = () => {
    setEditing(null);
    queryClient.invalidateQueries({ queryKey: ["games", "library"] });
  };

  const remove = (game: Game) => {
    setEditing(null);
    removeGame(game);
  };

  const scope = filters.status === "ALL" ? "your library" : statusMeta[filters.status].label;

  return (
    <Page>
      <PageHeader
        eyebrow="Games"
        title="Library"
        actions={
          <Button size="lg" onClick={() => openAdd("games")}>
            <Plus aria-hidden />
            Add game
          </Button>
        }
      />

      <div className="flex flex-col gap-4">
        <StatusFilter
          value={filters.status}
          stats={stats.data?.stats}
          onChange={(status) => setSearch({ status: status === "ALL" ? undefined : status })}
        />
        <div className="flex flex-wrap items-center gap-2.5">
          <SearchBox value={filters.q} onChange={(q) => setSearch({ q: q || undefined })} />
          <SortControl
            labels={sortLabels}
            sort={sort}
            dir={filters.dir}
            onSortChange={(next) => setSearch({ sort: next, dir: undefined })}
            onDirChange={(dir) => setSearch({ dir })}
          />
          <ViewToggle
            view={view}
            onChange={(next) => setSearch({ view: next === "list" ? "list" : undefined })}
          />
        </div>
      </div>

      {library.isPending ? (
        <LibrarySkeleton />
      ) : library.isError ? (
        <LoadError onRetry={() => library.refetch()} />
      ) : games.length === 0 && stats.data?.stats.totalGames === 0 ? (
        <EmptyLibrary library="games" />
      ) : games.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-2xl border border-dashed px-6 py-14 text-center">
          <p className="text-lg font-semibold">No games match</p>
          <p className="text-sm text-muted-foreground">Try another title or status.</p>
          <Button
            variant="outline"
            size="lg"
            onClick={() => setSearch({ status: undefined, q: undefined })}
          >
            Clear filters
          </Button>
        </div>
      ) : (
        <div className="flex flex-col gap-5">
          <p aria-live="polite" className="-mt-3 text-[13px] text-muted-foreground">
            {filters.q
              ? `${total} ${total === 1 ? "game matches" : "games match"} "${filters.q}"`
              : `Showing ${games.length} of ${total} in ${scope}`}
          </p>
          {view === "grid" ? (
            <ul className="grid grid-cols-2 gap-x-4 gap-y-6 sm:grid-cols-[repeat(auto-fill,minmax(168px,1fr))] sm:gap-x-5">
              {games.map((game) => (
                <li key={game.id}>
                  <GameCard game={game} onEdit={setEditing} />
                </li>
              ))}
            </ul>
          ) : (
            <GameTable games={games} onEdit={setEditing} />
          )}
          {library.hasNextPage && (
            <Button
              variant="outline"
              size="lg"
              className="self-center px-6"
              disabled={library.isFetchingNextPage}
              onClick={() => library.fetchNextPage()}
            >
              {library.isFetchingNextPage ? "Loading..." : "Show more"}
            </Button>
          )}
        </div>
      )}

      <EditGameSheet game={editing} onClose={closeEditor} onRemove={remove} />
    </Page>
  );
}

const placeholders = Array.from({ length: 12 }, (_, i) => `placeholder-${i}`);

function LibrarySkeleton() {
  return (
    <div className="grid grid-cols-2 gap-x-4 gap-y-6 sm:grid-cols-[repeat(auto-fill,minmax(168px,1fr))] sm:gap-x-5">
      {placeholders.map((key) => (
        <div key={key} className="flex flex-col gap-2.5">
          <Skeleton className="aspect-[3/4] rounded-xl" />
          <Skeleton className="h-4 w-3/4" />
        </div>
      ))}
    </div>
  );
}
