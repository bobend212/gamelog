import { cn } from "cn";
import { ArrowDownWideNarrow, ArrowUpNarrowWide, LayoutGrid, List } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";

export type SortDir = "ASC" | "DESC";
export type LibraryView = "grid" | "list";

export const defaultSortDir = (sort: string): SortDir => (sort === "TITLE" ? "ASC" : "DESC");

export const sortDir = (value: unknown) =>
  value === "ASC" || value === "DESC" ? (value as SortDir) : undefined;

export const sortKey = <S extends string>(labels: Record<S, string>, value: unknown) =>
  typeof value === "string" && value in labels ? (value as S) : undefined;

export const listView = (value: unknown) => (value === "list" ? ("list" as const) : undefined);

export function SortControl<S extends string>({
  labels,
  sort,
  dir,
  onSortChange,
  onDirChange,
}: {
  labels: Record<S, string>;
  sort: S;
  dir: SortDir;
  onSortChange: (sort: S) => void;
  onDirChange: (dir: SortDir) => void;
}) {
  const DirIcon = dir === "ASC" ? ArrowUpNarrowWide : ArrowDownWideNarrow;
  const nextDir = dir === "ASC" ? "DESC" : "ASC";

  return (
    <div className="flex items-center gap-2">
      <Select value={sort} onValueChange={(v) => onSortChange(v as S)}>
        <SelectTrigger aria-label="Sort by" className="h-10 min-w-40">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          {Object.entries<string>(labels).map(([key, label]) => (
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
  view: LibraryView;
  onChange: (view: LibraryView) => void;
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
