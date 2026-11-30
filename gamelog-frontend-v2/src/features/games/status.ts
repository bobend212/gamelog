import type { components } from "@/api/schema";
import type { GameStatus } from "./types";

type StatusMeta = {
  status: GameStatus;
  label: string;
  dot: string;
  chip: string;
  stat: keyof components["schemas"]["GameStats"];
};

export const statusMeta: Record<GameStatus, StatusMeta> = {
  PLAYING: {
    status: "PLAYING",
    label: "Playing",
    dot: "bg-status-playing",
    chip: "border-status-playing/60 bg-status-playing/15 text-status-playing",
    stat: "playing",
  },
  WISHLIST: {
    status: "WISHLIST",
    label: "Wishlist",
    dot: "bg-status-wishlist",
    chip: "border-status-wishlist/60 bg-status-wishlist/15 text-status-wishlist",
    stat: "wishlisted",
  },
  COMPLETED: {
    status: "COMPLETED",
    label: "Completed",
    dot: "bg-status-completed",
    chip: "border-status-completed/60 bg-status-completed/15 text-status-completed",
    stat: "completed",
  },
  ONLINE: {
    status: "ONLINE",
    label: "Online",
    dot: "bg-status-online",
    chip: "border-status-online/60 bg-status-online/15 text-status-online",
    stat: "online",
  },
  DROPPED: {
    status: "DROPPED",
    label: "Dropped",
    dot: "bg-status-dropped",
    chip: "border-status-dropped/60 bg-status-dropped/15 text-status-dropped",
    stat: "dropped",
  },
};

export const gameStatuses = [
  statusMeta.PLAYING,
  statusMeta.WISHLIST,
  statusMeta.COMPLETED,
  statusMeta.ONLINE,
  statusMeta.DROPPED,
];

export function isGameStatus(value: unknown): value is GameStatus {
  return typeof value === "string" && value in statusMeta;
}
