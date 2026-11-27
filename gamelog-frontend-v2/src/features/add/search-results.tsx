import type { UseQueryResult } from "@tanstack/react-query";
import { Check } from "lucide-react";
import type { ReactNode } from "react";
import { LoadError } from "@/components/load-error";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";

export function SearchResults<T>({
  query,
  search,
  noun,
  children,
}: {
  query: string;
  search: UseQueryResult<T[]>;
  noun: string;
  children: (items: T[]) => ReactNode;
}) {
  if (search.isPending) {
    return (
      <div className="flex flex-col gap-2 p-1">
        <Skeleton className="h-16 rounded-xl" />
        <Skeleton className="h-16 rounded-xl" />
        <Skeleton className="h-16 rounded-xl" />
      </div>
    );
  }
  if (search.isError) {
    return (
      <div className="p-2">
        <LoadError onRetry={() => search.refetch()} />
      </div>
    );
  }
  if (search.data.length === 0) {
    return (
      <div className="px-3 py-8 text-center">
        <p className="font-semibold">
          No {noun} found for "{query}"
        </p>
        <p className="text-sm text-muted-foreground">
          Check the spelling or try the original title.
        </p>
      </div>
    );
  }
  return (
    <ul aria-label="Results" className="flex flex-col gap-1">
      {children(search.data)}
    </ul>
  );
}

export function ResultRow({
  cover,
  title,
  subtitle,
  year,
  children,
}: {
  cover: ReactNode;
  title: string;
  subtitle?: string | null;
  year: string | null;
  children: ReactNode;
}) {
  return (
    <li className="flex flex-wrap items-center gap-x-3 gap-y-2 rounded-xl p-2.5 hover:bg-accent/40">
      {cover}
      <div className="min-w-0 flex-1 basis-40">
        <p className="leading-snug font-semibold">{title}</p>
        <p className="text-[13px] text-muted-foreground">
          {[subtitle, year ? year.slice(0, 4) : "TBA"].filter(Boolean).join(" · ")}
        </p>
      </div>
      {children}
    </li>
  );
}

export function AddedActions({
  label,
  open,
  undoing,
  onUndo,
}: {
  label: string;
  open: ReactNode;
  undoing: boolean;
  onUndo: () => void;
}) {
  return (
    <div className="ml-auto flex items-center gap-1">
      <span className="flex items-center gap-1.5 text-[13px] font-semibold text-status-completed">
        <Check className="size-4" aria-hidden />
        Added to {label}
      </span>
      <Button variant="ghost" size="lg" asChild>
        {open}
      </Button>
      <Button variant="ghost" size="lg" disabled={undoing} onClick={onUndo}>
        Undo
      </Button>
    </div>
  );
}

export function OwnedActions({ badge, open }: { badge: ReactNode; open: ReactNode }) {
  return (
    <div className="ml-auto flex items-center gap-2">
      {badge}
      <Button variant="ghost" size="lg" asChild>
        {open}
      </Button>
    </div>
  );
}

export function AddButtons<T extends string>({
  title,
  options,
  disabled,
  onAdd,
}: {
  title: string;
  options: { value: T; label: string }[];
  disabled: boolean;
  onAdd: (value: T) => void;
}) {
  return (
    <fieldset aria-label={`Add ${title} as`} className="ml-auto flex min-w-0 gap-1.5">
      {options.map((option, i) => (
        <Button
          key={option.value}
          variant={i === 0 ? "default" : "outline"}
          size="lg"
          disabled={disabled}
          onClick={() => onAdd(option.value)}
        >
          {option.label}
        </Button>
      ))}
    </fieldset>
  );
}
