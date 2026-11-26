import { useQuery } from "@tanstack/react-query";
import { cn } from "cn";
import { LoadError } from "@/components/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { gamesDashboardQuery } from "./queries";
import { gameStatuses } from "./status";

const shownStatuses = gameStatuses.filter((s) => s.status !== "PLAYING");

export function LibraryStats() {
  const { data, isPending, isError, refetch } = useQuery(gamesDashboardQuery);

  return (
    <section aria-labelledby="library-stats" className="flex flex-col gap-3">
      <div className="flex flex-wrap items-baseline justify-between gap-3">
        <h2 id="library-stats" className="font-heading text-xl font-semibold tracking-tight">
          Your library
        </h2>
        {data && (
          <span className="text-sm text-muted-foreground">{data.stats?.totalGames ?? 0} games</span>
        )}
      </div>
      {isPending ? (
        <Skeleton className="h-16 rounded-2xl" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <ul className="flex flex-wrap gap-x-8 gap-y-3 rounded-2xl border bg-card px-5 py-4">
          {shownStatuses.map((s) => (
            <li key={s.status} className="flex items-baseline gap-2">
              <span className="font-heading text-2xl font-semibold tracking-tight">
                {data.stats?.[s.stat] ?? 0}
              </span>
              <span className="flex items-center gap-1.5 text-[13px] text-muted-foreground">
                <span className={cn("size-2 shrink-0 rounded-full", s.dot)} aria-hidden />
                {s.label}
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
