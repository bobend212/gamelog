import { cn } from "cn";
import { ArrowDownWideNarrow, ArrowUpNarrowWide, LayoutGrid, List } from "lucide-react";
import type { components } from "@/api/schema";
import { FilterChips } from "@/components/filter-chips";
import { Button } from "@/components/ui/button";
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
  return (
    <FilterChips
      label="Filter by status"
      value={value}
      onChange={onChange}
      options={[
        { value: "ALL", label: "All", count: stats?.totalGames },
        ...gameStatuses.map((s) => ({
          value: s.status,
          label: s.label,
          dot: s.dot,
          count: stats?.[s.stat],
        })),
      ]}
    />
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
