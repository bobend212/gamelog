import type { components } from "@/api/schema";
import type { Game, GamePage } from "@/features/games/types";

export function aGame(overrides: Partial<Game> & Pick<Game, "id" | "title">): Game {
  return {
    status: "WISHLIST",
    rating: null,
    notes: null,
    platform: null,
    favorite: false,
    createdAt: "2025-03-14T10:00:00+01:00",
    updatedAt: "2026-11-20T10:00:00+01:00",
    completedAt: null,
    igdbId: overrides.id + 1000,
    releaseDate: null,
    imageUrl: null,
    playTime: null,
    ...overrides,
  };
}

export function aPage(
  content: Game[],
  page = 0,
  totalElements = content.length,
  size = 48,
): GamePage {
  return { content, page, size, totalElements, totalPages: Math.ceil(totalElements / size) || 1 };
}

export const dashboard: components["schemas"]["DashboardResponse"] = {
  stats: {
    totalGames: 336,
    wishlisted: 78,
    playing: 2,
    completed: 147,
    dropped: 100,
    online: 10,
  },
  playTime: {
    totalHours: 3274,
    completedHours: 2763,
    droppedHours: 492,
  },
  yearlyCompletions: [],
  recentlyUpdated: [],
};
