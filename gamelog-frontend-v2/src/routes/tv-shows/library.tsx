import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { createFileRoute } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { EmptyLibrary } from "@/components/empty-library";
import { FilterChips } from "@/components/filter-chips";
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
import { servicesQuery } from "@/features/services/queries";
import { tvLibraryQuery, tvProvidersQuery, tvStatsQuery } from "@/features/tv-shows/queries";
import { isTrackingType, trackingMeta, trackingTypes } from "@/features/tv-shows/tracking";
import { TVCard } from "@/features/tv-shows/tv-card";
import { TVTable } from "@/features/tv-shows/tv-table";
import type { TrackingType, TVShowSort } from "@/features/tv-shows/types";
import { useContentLanguage } from "@/lib/content-language";
import { MY_SERVICES, type ProviderChoice, providerChoice } from "@/lib/search-params";

const sortLabels = {
  UPDATED_AT: "Last updated",
  CREATED_AT: "Date added",
  TITLE: "Title",
  FIRST_AIR_DATE: "First aired",
} satisfies Record<TVShowSort, string>;

const DEFAULT_TYPE = "WATCHING";

type TVLibrarySearch = {
  type?: TrackingType | "ALL";
  q?: string;
  provider?: ProviderChoice;
  sort?: TVShowSort;
  dir?: SortDir;
  view?: "list";
};

export const Route = createFileRoute("/tv-shows/library")({
  validateSearch: (search: Record<string, unknown>): TVLibrarySearch => ({
    type: search.type === "ALL" ? "ALL" : isTrackingType(search.type) ? search.type : undefined,
    q: typeof search.q === "string" && search.q !== "" ? search.q : undefined,
    provider: providerChoice(search.provider),
    sort: sortKey(sortLabels, search.sort),
    dir: sortDir(search.dir),
    view: listView(search.view),
  }),
  component: TVLibraryPage,
});

const placeholders = Array.from({ length: 12 }, (_, i) => `placeholder-${i}`);

function TVLibraryPage() {
  const search = Route.useSearch();
  const navigate = Route.useNavigate();
  const openAdd = useOpenAdd();
  const sort = search.sort ?? "UPDATED_AT";
  const filters = {
    type: search.type ?? DEFAULT_TYPE,
    q: search.q ?? "",
    provider: search.provider,
    sort,
    dir: search.dir ?? defaultSortDir(sort),
  };
  const view = search.view ?? "grid";
  const language = useContentLanguage();
  const library = useInfiniteQuery(tvLibraryQuery(filters, language));
  const stats = useQuery(tvStatsQuery(filters.provider));
  const allStats = useQuery(tvStatsQuery());
  const providers = useQuery(tvProvidersQuery(filters.type));
  const services = useQuery(servicesQuery);
  const showMyServices =
    filters.provider === MY_SERVICES ||
    (services.data?.some((service) => service.subscribed) ?? false);
  const myStats = useQuery({ ...tvStatsQuery(MY_SERVICES), enabled: showMyServices });
  const myServicesCount =
    myStats.data &&
    (filters.type === "ALL" ? myStats.data.total : myStats.data[trackingMeta[filters.type].stat]);
  const providerName =
    filters.provider === MY_SERVICES
      ? "your services"
      : providers.data?.find((provider) => provider.id === filters.provider)?.name;
  const shows = library.data?.pages.flatMap((page) => page.content) ?? [];
  const total = library.data?.pages[0]?.totalElements ?? 0;
  const scope = filters.type === "ALL" ? "your TV shows" : trackingMeta[filters.type].label;

  const setSearch = (patch: TVLibrarySearch) =>
    navigate({ search: (prev) => ({ ...prev, ...patch }), replace: true });

  return (
    <Page>
      <PageHeader
        eyebrow="TV shows"
        title="Library"
        actions={
          <Button size="lg" onClick={() => openAdd("tv")}>
            <Plus aria-hidden />
            Add show
          </Button>
        }
      />

      <div className="flex flex-col gap-4">
        <FilterChips
          label="Filter by status"
          value={filters.type}
          onChange={(type) => setSearch({ type: type === DEFAULT_TYPE ? undefined : type })}
          options={[
            { value: "ALL", label: "All", count: stats.data?.total },
            ...trackingTypes.map((t) => ({
              value: t.type,
              label: t.label,
              dot: t.dot,
              count: stats.data?.[t.stat],
            })),
          ]}
        />
        <ProviderFilter
          providers={providers.data ?? []}
          value={filters.provider}
          onChange={(provider) => setSearch({ provider })}
          myServices={showMyServices ? { count: myServicesCount } : undefined}
        />
        <div className="flex flex-wrap items-center gap-2.5">
          <SearchBox
            label="Search your TV shows"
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

      {library.isPending ? (
        <div className="grid grid-cols-2 gap-x-4 gap-y-6 sm:grid-cols-[repeat(auto-fill,minmax(168px,1fr))] sm:gap-x-5">
          {placeholders.map((key) => (
            <div key={key} className="flex flex-col gap-2.5">
              <Skeleton className="aspect-[2/3] rounded-xl" />
              <Skeleton className="h-4 w-3/4" />
            </div>
          ))}
        </div>
      ) : library.isError ? (
        <LoadError onRetry={() => library.refetch()} />
      ) : shows.length === 0 && allStats.data?.total === 0 ? (
        <EmptyLibrary library="tv" />
      ) : shows.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-2xl border border-dashed px-6 py-14 text-center">
          <p className="text-lg font-semibold">No TV shows match</p>
          <p className="text-sm text-muted-foreground">Try another title, status or service.</p>
          <Button
            variant="outline"
            size="lg"
            onClick={() => setSearch({ type: "ALL", q: undefined, provider: undefined })}
          >
            Clear filters
          </Button>
        </div>
      ) : (
        <div className="flex flex-col gap-5">
          <p aria-live="polite" className="-mt-3 text-[13px] text-muted-foreground">
            {filters.q
              ? `${total} ${total === 1 ? "show matches" : "shows match"} "${filters.q}"`
              : filters.provider !== undefined
                ? `${total} ${total === 1 ? "show" : "shows"}${providerName ? ` on ${providerName}` : ""}${filters.type === "ALL" ? "" : ` in ${scope}`}`
                : `Showing ${shows.length} of ${total} in ${scope}`}
          </p>
          {view === "grid" ? (
            <ul className="grid grid-cols-2 gap-x-4 gap-y-6 sm:grid-cols-[repeat(auto-fill,minmax(168px,1fr))] sm:gap-x-5">
              {shows.map((show) => (
                <li key={show.id}>
                  <TVCard show={show} />
                </li>
              ))}
            </ul>
          ) : (
            <TVTable shows={shows} />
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
    </Page>
  );
}
