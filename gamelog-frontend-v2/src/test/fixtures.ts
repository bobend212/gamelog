import type { components } from "@/api/schema";
import type { CurrentUser } from "@/features/auth/queries";
import type { Game, GamePage } from "@/features/games/types";
import type { Movie, MovieListItem, MoviePage } from "@/features/movies/types";
import type {
  Episode,
  Season,
  TVShow,
  TVShowListItem,
  TVShowPage,
  TVShowStats,
} from "@/features/tv-shows/types";

export const currentUser: CurrentUser = { id: 1, username: "owner", role: "ADMIN" };

export const netflix = { id: 8, name: "Netflix", logoPath: "/netflix.png" };
export const hboMax = { id: 1899, name: "HBO Max", logoPath: "/max.png" };
export const disneyPlus = { id: 337, name: "Disney Plus", logoPath: "/disney.png" };
export const primeVideo = { id: 119, name: "Amazon Prime Video", logoPath: "/prime.png" };
export const appleTvAmazonChannel = {
  id: 2243,
  name: "Apple TV Amazon Channel",
  logoPath: "/apple-amazon.png",
};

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

export function aSeason(overrides: Partial<Season> & Pick<Season, "id" | "seasonNumber">): Season {
  return {
    name: `Season ${overrides.seasonNumber}`,
    airDate: "2024-01-10",
    episodeCount: 8,
    watchedCount: 0,
    airedEpisodeCount: overrides.episodeCount ?? 8,
    rating: null,
    ...overrides,
  };
}

export function anEpisode(
  overrides: Partial<Episode> & Pick<Episode, "episodeNumber" | "name">,
): Episode {
  return {
    overview: "",
    airDate: "2022-11-13",
    runtime: 45,
    stillPath: null,
    voteAverage: 7.5,
    episodeType: "standard",
    ...overrides,
  };
}

export type TVShowFixture = TVShow & TVShowListItem;

export function aTVShow(
  overrides: Partial<TVShowFixture> & Pick<TVShowFixture, "id" | "name">,
): TVShowFixture {
  return {
    tmdbId: overrides.id + 5000,
    originalName: overrides.name,
    firstAirDate: "2022-09-01",
    numberOfEpisodes: 0,
    numberOfSeasons: 0,
    posterPath: null,
    lastAirDate: null,
    status: "Returning Series",
    trackingType: "WATCHING",
    seasons: [],
    totalWatchedEpisodes: 0,
    airedEpisodes: 0,
    percentageProgress: 0,
    ratingOverall: null,
    updatedAt: "2026-11-20T10:00:00+01:00",
    nextEpisode: null,
    nextEpisodeAired: false,
    nextEpisodeAirDate: null,
    vodProviders: [],
    ...overrides,
  };
}

export function aTVPage(content: TVShowListItem[]): TVShowPage {
  return { content, page: 0, size: 48, totalElements: content.length, totalPages: 1 };
}

export const tvStats: TVShowStats = {
  total: 157,
  watching: 28,
  upToDate: 13,
  completed: 67,
  onHold: 6,
  dropped: 10,
  wishlist: 33,
};

export type MovieFixture = Movie & MovieListItem;

export function aMovie(
  overrides: Partial<MovieFixture> & Pick<MovieFixture, "id" | "title">,
): MovieFixture {
  return {
    tmdbId: overrides.id + 9000,
    originalTitle: overrides.title,
    overview: null,
    releaseDate: "2024-01-01",
    releaseDatePl: null,
    digitalReleaseDate: null,
    digitalReleaseDatePl: null,
    availableDate: overrides.releaseDate === undefined ? "2024-01-01" : overrides.releaseDate,
    runtime: 0,
    status: "Released",
    poster: null,
    genres: [],
    vodProviders: [],
    createdAt: "2026-11-01T10:00:00+01:00",
    trailerKey: null,
    backdrops: [],
    ...overrides,
  };
}

export function aMoviePage(content: MovieListItem[]): MoviePage {
  return { content, page: 0, size: 48, totalElements: content.length, totalPages: 1 };
}
