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
      <h2 id="library-stats" className="text-xl font-semibold tracking-tight">
        Your library
      </h2>
      {isPending ? (
        <Skeleton className="h-[230px] rounded-2xl sm:h-[76px]" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <ul className="grid grid-cols-2 gap-px overflow-hidden rounded-2xl border bg-border sm:grid-cols-5">
          <Stat label="Total" count={data.stats?.totalGames} className="col-span-2 sm:col-span-1" />
          {shownStatuses.map((s) => (
            <Stat key={s.status} label={s.label} dot={s.dot} count={data.stats?.[s.stat]} />
          ))}
        </ul>
      )}
    </section>
  );
}

function Stat({
  label,
  dot,
  count,
  className,
}: {
  label: string;
  dot?: string;
  count?: number;
  className?: string;
}) {
  return (
    <li className={cn("flex flex-col gap-1 bg-card px-4 py-3", className)}>
      <span className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
        {dot && <span className={cn("size-2 shrink-0 rounded-full", dot)} aria-hidden />}
        {label}
      </span>
      <span className="text-2xl font-semibold tracking-tight tabular-nums">{count ?? 0}</span>
    </li>
  );
}
