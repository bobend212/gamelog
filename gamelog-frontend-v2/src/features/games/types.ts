import type { components, operations } from "@/api/schema";

export type Game = components["schemas"]["GameResponse"];
export type GamePage = components["schemas"]["PageResponseGameResponse"];
export type GameUpdate = components["schemas"]["GameUpdateRequest"];
export type GameDetails = components["schemas"]["GameDetailsResponse"];
export type GameStatus = Game["status"];
export type GameSort = NonNullable<
  NonNullable<operations["getGames"]["parameters"]["query"]>["sortBy"]
>;
