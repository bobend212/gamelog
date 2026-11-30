import type { components } from "@/api/schema";
import { FilterChips } from "@/components/filter-chips";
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
