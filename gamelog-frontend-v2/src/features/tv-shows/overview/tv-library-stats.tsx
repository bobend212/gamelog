import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { cn } from "cn";
import { LoadError } from "@/components/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { tvStatsQuery } from "../queries";
import { trackingTypes } from "../tracking";
import type { TrackingType } from "../types";

export function TVLibraryStats() {
  const { data, isPending, isError, refetch } = useQuery(tvStatsQuery());

  return (
    <section aria-labelledby="tv-library-stats" className="flex flex-col gap-3">
      <h2 id="tv-library-stats" className="text-xl font-semibold tracking-tight">
        Your library
      </h2>
      {isPending ? (
        <Skeleton className="h-[306px] rounded-2xl sm:h-[153px] lg:h-[76px]" />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <ul className="grid grid-cols-2 gap-px overflow-hidden rounded-2xl border bg-border sm:grid-cols-4 lg:grid-cols-7">
          <Stat label="Total" count={data.total} className="col-span-2 lg:col-span-1" />
          {trackingTypes.map((t) => (
            <Stat key={t.type} label={t.label} dot={t.dot} type={t.type} count={data[t.stat]} />
          ))}
        </ul>
      )}
    </section>
  );
}

function Stat({
  label,
  dot,
  type,
  count,
  className,
}: {
  label: string;
  dot?: string;
  type?: TrackingType;
  count: number;
  className?: string;
}) {
  return (
    <li className={cn("bg-card", className)}>
      <Link
        to="/tv-shows/library"
        search={{ type: type ?? "ALL" }}
        className="flex h-full flex-col gap-1 px-4 py-3 transition-colors hover:bg-accent"
      >
        <span className="flex items-center gap-1.5 text-xs font-medium whitespace-nowrap text-muted-foreground">
          {dot && <span className={cn("size-2 shrink-0 rounded-full", dot)} aria-hidden />}
          {label}
        </span>
        <span className="text-2xl font-semibold tracking-tight tabular-nums">{count}</span>
      </Link>
    </li>
  );
}
