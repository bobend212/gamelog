import type { components, operations } from "@/api/schema";

export type TVShow = components["schemas"]["TVShowResponse"];
export type TVShowListItem = components["schemas"]["TVShowListResponse"];
export type TVShowPage = components["schemas"]["PageResponseTVShowListResponse"];
export type Season = components["schemas"]["SeasonResponse"];
export type Episode = components["schemas"]["EpisodeResponse"];
export type TVShowStats = components["schemas"]["TVShowStatsResponse"];
export type TrackingType = TVShow["trackingType"];
export type TVShowSort = NonNullable<
  NonNullable<operations["getAllTVShows"]["parameters"]["query"]>["sortBy"]
>;
