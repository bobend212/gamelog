import { cn } from "cn";
import { ArrowDownWideNarrow, ArrowUpNarrowWide, LayoutGrid, List, Search } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import type { components } from "@/api/schema";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { gameStatuses } from "../status";
import type { GameSort, GameStatus } from "../types";

export const sortLabels = {
  UPDATED_AT: "Last updated",
  CREATED_AT: "Date added",
  TITLE: "Title",
  RELEASE_DATE: "Release date",
  RATING: "Rating",
  COMPLETED_AT: "Completed on",
} satisfies Partial<Record<GameSort, string>>;

export type LibrarySort = keyof typeof sortLabels;

export function StatusFilter({
  value,
  stats,
  onChange,
}: {
  value: GameStatus | "ALL";
  stats?: components["schemas"]["GameStats"];
  onChange: (status: GameStatus | "ALL") => void;
}) {
  const options = [
    { status: "ALL" as const, label: "All", dot: null, count: stats?.totalGames },
    ...gameStatuses.map((s) => ({ ...s, count: stats?.[s.stat] })),
  ];

  return (
    <fieldset
      aria-label="Filter by status"
      className="min-w-0 -mx-1 flex gap-2 overflow-x-auto px-1 pb-1"
    >
      {options.map((option) => {
        const active = option.status === value;
        return (
          <button
            key={option.status}
            type="button"
            aria-pressed={active}
            onClick={() => onChange(option.status)}
            className={cn(
              "flex min-h-10 shrink-0 cursor-pointer items-center gap-2 rounded-full border px-3.5 text-[13.5px] font-semibold outline-ring transition-colors focus-visible:outline-2",
              active
                ? "border-foreground bg-foreground text-background"
                : "text-muted-foreground hover:border-muted-foreground/50 hover:text-foreground",
            )}
          >
            {option.dot && <span className={cn("size-2 rounded-full", option.dot)} aria-hidden />}
            {option.label}
            {option.count != null && (
              <span className={cn("text-xs tabular-nums", active ? "opacity-70" : "opacity-80")}>
                {option.count}
              </span>
            )}
          </button>
        );
      })}
    </fieldset>
  );
}

export function SearchBox({ value, onChange }: { value: string; onChange: (q: string) => void }) {
  const [text, setText] = useState(value);
  const onChangeRef = useRef(onChange);
  onChangeRef.current = onChange;

  useEffect(() => setText(value), [value]);

  useEffect(() => {
    if (text === value) return;
    const timer = setTimeout(() => onChangeRef.current(text), 300);
    return () => clearTimeout(timer);
  }, [text, value]);

  return (
    <label className="relative flex-1 basis-60">
      <span className="sr-only">Search your library</span>
      <Search
        className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
        aria-hidden
      />
      <Input
        type="search"
        placeholder="Search your library"
        className="h-10 pl-9"
        value={text}
        onChange={(e) => setText(e.target.value)}
      />
    </label>
  );
}

export function SortControl({
  sort,
  dir,
  onSortChange,
  onDirChange,
}: {
  sort: LibrarySort;
  dir: "ASC" | "DESC";
  onSortChange: (sort: LibrarySort) => void;
  onDirChange: (dir: "ASC" | "DESC") => void;
}) {
  const DirIcon = dir === "ASC" ? ArrowUpNarrowWide : ArrowDownWideNarrow;
  const nextDir = dir === "ASC" ? "DESC" : "ASC";

  return (
    <div className="flex items-center gap-2">
      <Select value={sort} onValueChange={(v) => onSortChange(v as LibrarySort)}>
        <SelectTrigger aria-label="Sort by" className="h-10 min-w-40">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          {Object.entries(sortLabels).map(([key, label]) => (
            <SelectItem key={key} value={key}>
              {label}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
      <Button
        variant="outline"
        size="icon-lg"
        className="size-10"
        aria-label={dir === "ASC" ? "Sorted ascending" : "Sorted descending"}
        title={`Switch to ${nextDir === "ASC" ? "ascending" : "descending"}`}
        onClick={() => onDirChange(nextDir)}
      >
        <DirIcon aria-hidden />
      </Button>
    </div>
  );
}

export function ViewToggle({
  view,
  onChange,
}: {
  view: "grid" | "list";
  onChange: (view: "grid" | "list") => void;
}) {
  const options = [
    { value: "grid" as const, label: "Grid view", icon: LayoutGrid },
    { value: "list" as const, label: "List view", icon: List },
  ];

  return (
    <fieldset aria-label="View" className="min-w-0 flex gap-1 rounded-lg border p-1">
      {options.map(({ value, label, icon: Icon }) => (
        <button
          key={value}
          type="button"
          aria-label={label}
          aria-pressed={view === value}
          onClick={() => onChange(value)}
          className={cn(
            "flex size-8 cursor-pointer items-center justify-center rounded-md outline-ring focus-visible:outline-2 pointer-coarse:size-10",
            view === value
              ? "bg-accent text-foreground"
              : "text-muted-foreground hover:text-foreground",
          )}
        >
          <Icon className="size-4" aria-hidden />
        </button>
      ))}
    </fieldset>
  );
}
