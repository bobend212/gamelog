import type { TrackingType, TVShowStats } from "./types";

type TrackingMeta = {
  type: TrackingType;
  label: string;
  dot: string;
  chip: string;
  stat: keyof TVShowStats;
};

export const trackingMeta: Record<TrackingType, TrackingMeta> = {
  WATCHING: {
    type: "WATCHING",
    label: "Watching",
    dot: "bg-status-playing",
    chip: "border-status-playing/60 bg-status-playing/15 text-status-playing",
    stat: "watching",
  },
  UP_TO_DATE: {
    type: "UP_TO_DATE",
    label: "Up to date",
    dot: "bg-status-online",
    chip: "border-status-online/60 bg-status-online/15 text-status-online",
    stat: "upToDate",
  },
  COMPLETED: {
    type: "COMPLETED",
    label: "Completed",
    dot: "bg-status-completed",
    chip: "border-status-completed/60 bg-status-completed/15 text-status-completed",
    stat: "completed",
  },
  ON_HOLD: {
    type: "ON_HOLD",
    label: "On hold",
    dot: "bg-status-on-hold",
    chip: "border-status-on-hold/60 bg-status-on-hold/15 text-status-on-hold",
    stat: "onHold",
  },
  DROPPED: {
    type: "DROPPED",
    label: "Dropped",
    dot: "bg-status-dropped",
    chip: "border-status-dropped/60 bg-status-dropped/15 text-status-dropped",
    stat: "dropped",
  },
  WISHLIST: {
    type: "WISHLIST",
    label: "Wishlist",
    dot: "bg-status-wishlist",
    chip: "border-status-wishlist/60 bg-status-wishlist/15 text-status-wishlist",
    stat: "wishlist",
  },
};

export const trackingTypes = [
  trackingMeta.WATCHING,
  trackingMeta.UP_TO_DATE,
  trackingMeta.COMPLETED,
  trackingMeta.ON_HOLD,
  trackingMeta.DROPPED,
  trackingMeta.WISHLIST,
];

export function isTrackingType(value: unknown): value is TrackingType {
  return typeof value === "string" && value in trackingMeta;
}
