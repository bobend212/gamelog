import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { createFileRoute } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { Page, PageHeader } from "@/components/layout/page";
import { LoadError } from "@/components/load-error";
import { SearchBox } from "@/components/search-box";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { ProviderFilter } from "@/components/vod-providers";
import { useOpenAdd } from "@/features/add/add-dialog";
import { ComingSoon } from "@/features/movies/coming-soon";
import { MovieCard } from "@/features/movies/movie-card";
import { MovieSyncDialog } from "@/features/movies/movie-sync-dialog";
import { movieProvidersQuery, watchlistQuery } from "@/features/movies/queries";

type WatchlistSearch = { provider?: string; q?: string };

const nonEmpty = (value: unknown) =>
  typeof value === "string" && value !== "" ? value : undefined;

export const Route = createFileRoute("/movies/")({
  validateSearch: (search: Record<string, unknown>): WatchlistSearch => ({
    provider: nonEmpty(search.provider),
    q: nonEmpty(search.q),
  }),
  component: WatchlistPage,
});

const placeholders = Array.from({ length: 12 }, (_, i) => `placeholder-${i}`);

function WatchlistPage() {
  const search = Route.useSearch();
  const navigate = Route.useNavigate();
  const openAdd = useOpenAdd();
  const filters = { provider: search.provider ?? "", q: search.q ?? "" };
  const watchlist = useInfiniteQuery(watchlistQuery(filters));
  const providers = useQuery(movieProvidersQuery);
  const movies = watchlist.data?.pages.flatMap((page) => page.content) ?? [];
  const total = watchlist.data?.pages[0]?.totalElements ?? 0;
  const filtered = filters.provider !== "" || filters.q !== "";

  const setSearch = (patch: WatchlistSearch) =>
    navigate({ search: (prev) => ({ ...prev, ...patch }), replace: true });

  return (
    <Page>
      <PageHeader
        eyebrow="Movies"
        title="Watchlist"
        actions={
          <>
            <MovieSyncDialog />
            <Button size="lg" onClick={() => openAdd("movies")}>
              <Plus aria-hidden />
              Add movie
            </Button>
          </>
        }
      />

      <div className="flex flex-col gap-4">
        <ProviderFilter
          providers={providers.data ?? []}
          value={filters.provider}
          onChange={(provider) => setSearch({ provider })}
        />
        <div className="flex">
          <SearchBox
            label="Search your watchlist"
            value={filters.q}
            onChange={(q) => setSearch({ q: q || undefined })}
          />
        </div>
      </div>

      {!filters.provider && <ComingSoon q={filters.q} />}

      {watchlist.isPending ? (
        <div className="grid grid-cols-2 gap-x-4 gap-y-6 sm:grid-cols-[repeat(auto-fill,minmax(168px,1fr))] sm:gap-x-5">
          {placeholders.map((key) => (
            <div key={key} className="flex flex-col gap-2.5">
              <Skeleton className="aspect-[2/3] rounded-xl" />
              <Skeleton className="h-4 w-3/4" />
            </div>
          ))}
        </div>
      ) : watchlist.isError ? (
        <LoadError onRetry={() => watchlist.refetch()} />
      ) : movies.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-2xl border border-dashed px-6 py-14 text-center">
          {filtered ? (
            <>
              <p className="text-lg font-semibold">No movies match</p>
              <p className="text-sm text-muted-foreground">Try another title or service.</p>
              <Button
                variant="outline"
                size="lg"
                onClick={() => setSearch({ provider: undefined, q: undefined })}
              >
                Clear filters
              </Button>
            </>
          ) : (
            <>
              <p className="text-lg font-semibold">Your watchlist is empty</p>
              <p className="text-sm text-muted-foreground">Add a movie you want to see.</p>
              <Button size="lg" onClick={() => openAdd("movies")}>
                <Plus aria-hidden />
                Add movie
              </Button>
            </>
          )}
        </div>
      ) : (
        <div className="flex flex-col gap-5">
          <p aria-live="polite" className="text-[13px] text-muted-foreground">
            {filters.q
              ? `${total} ${total === 1 ? "movie matches" : "movies match"} "${filters.q}"`
              : filters.provider
                ? `${total} ${total === 1 ? "movie" : "movies"} on ${filters.provider}`
                : `Showing ${movies.length} of ${total} released movies`}
          </p>
          <ul className="grid grid-cols-2 gap-x-4 gap-y-6 sm:grid-cols-[repeat(auto-fill,minmax(168px,1fr))] sm:gap-x-5">
            {movies.map((movie) => (
              <li key={movie.id}>
                <MovieCard movie={movie} />
              </li>
            ))}
          </ul>
          {watchlist.hasNextPage && (
            <Button
              variant="outline"
              size="lg"
              className="self-center px-6"
              disabled={watchlist.isFetchingNextPage}
              onClick={() => watchlist.fetchNextPage()}
            >
              {watchlist.isFetchingNextPage ? "Loading..." : "Show more"}
            </Button>
          )}
        </div>
      )}
    </Page>
  );
}
