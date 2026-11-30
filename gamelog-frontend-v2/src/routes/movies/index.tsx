import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { createFileRoute } from "@tanstack/react-router";
import { Plus } from "lucide-react";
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
import { ProviderFilter } from "@/components/vod-providers";
import { useOpenAdd } from "@/features/add/add-dialog";
import { ComingSoon } from "@/features/movies/coming-soon";
import { GenreFilter } from "@/features/movies/genre-filter";
import { MovieCard } from "@/features/movies/movie-card";
import { MovieSyncDialog } from "@/features/movies/movie-sync-dialog";
import { MovieTable } from "@/features/movies/movie-table";
import {
  movieGenresQuery,
  movieProvidersQuery,
  myServicesMovieCountQuery,
  watchlistQuery,
} from "@/features/movies/queries";
import type { MovieSort } from "@/features/movies/types";
import { servicesQuery } from "@/features/services/queries";
import { useContentLanguage } from "@/lib/content-language";
import {
  MY_SERVICES,
  nonEmpty,
  type ProviderChoice,
  positiveInt,
  providerChoice,
} from "@/lib/search-params";

const sortLabels = {
  RELEASE_DATE: "Release date",
  CREATED_AT: "Date added",
  TITLE: "Title",
} satisfies Record<MovieSort, string>;

type WatchlistSearch = {
  provider?: ProviderChoice;
  q?: string;
  genre?: number;
  sort?: MovieSort;
  dir?: SortDir;
  view?: "list";
};

export const Route = createFileRoute("/movies/")({
  validateSearch: (search: Record<string, unknown>): WatchlistSearch => ({
    provider: providerChoice(search.provider),
    q: nonEmpty(search.q),
    genre: positiveInt(search.genre),
    sort: sortKey(sortLabels, search.sort),
    dir: sortDir(search.dir),
    view: listView(search.view),
  }),
  component: WatchlistPage,
});

const placeholders = Array.from({ length: 12 }, (_, i) => `placeholder-${i}`);

function WatchlistPage() {
  const search = Route.useSearch();
  const navigate = Route.useNavigate();
  const openAdd = useOpenAdd();
  const sort = search.sort ?? "RELEASE_DATE";
  const filters = {
    provider: search.provider,
    q: search.q ?? "",
    genre: search.genre,
    sort,
    dir: search.dir ?? defaultSortDir(sort),
  };
  const view = search.view ?? "grid";
  const language = useContentLanguage();
  const watchlist = useInfiniteQuery(watchlistQuery(filters, language));
  const providers = useQuery(movieProvidersQuery(filters.genre));
  const genres = useQuery(movieGenresQuery(language, filters.provider));
  const services = useQuery(servicesQuery);
  const showMyServices =
    filters.provider === MY_SERVICES ||
    (services.data?.some((service) => service.subscribed) ?? false);
  const myServicesCount = useQuery({
    ...myServicesMovieCountQuery(filters.genre),
    enabled: showMyServices,
  });
  const genreName = genres.data?.find((genre) => genre.id === filters.genre)?.name;
  const providerName =
    filters.provider === MY_SERVICES
      ? "your services"
      : providers.data?.find((provider) => provider.id === filters.provider)?.name;
  const movies = watchlist.data?.pages.flatMap((page) => page.content) ?? [];
  const total = watchlist.data?.pages[0]?.totalElements ?? 0;
  const filtered =
    filters.provider !== undefined || filters.q !== "" || filters.genre !== undefined;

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
          myServices={showMyServices ? { count: myServicesCount.data } : undefined}
        />
        <GenreFilter
          genres={genres.data ?? []}
          value={filters.genre}
          onChange={(genre) => setSearch({ genre })}
        />
        <div className="flex flex-wrap items-center gap-2.5">
          <SearchBox
            label="Search your watchlist"
            value={filters.q}
            onChange={(q) => setSearch({ q: q || undefined })}
          />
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

      {filters.provider === undefined && <ComingSoon q={filters.q} genre={filters.genre} />}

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
              <p className="text-sm text-muted-foreground">Try another title, service or genre.</p>
              <Button
                variant="outline"
                size="lg"
                onClick={() => setSearch({ provider: undefined, q: undefined, genre: undefined })}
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
              : filters.provider !== undefined || filters.genre !== undefined
                ? `${total} ${total === 1 ? "movie" : "movies"}${genreName ? ` in ${genreName}` : ""}${providerName ? ` on ${providerName}` : ""}`
                : `Showing ${movies.length} of ${total} released movies`}
          </p>
          {view === "grid" ? (
            <ul className="grid grid-cols-2 gap-x-4 gap-y-6 sm:grid-cols-[repeat(auto-fill,minmax(168px,1fr))] sm:gap-x-5">
              {movies.map((movie) => (
                <li key={movie.id}>
                  <MovieCard movie={movie} />
                </li>
              ))}
            </ul>
          ) : (
            <MovieTable movies={movies} />
          )}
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
