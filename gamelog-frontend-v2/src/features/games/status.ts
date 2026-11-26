import type { components } from "@/api/schema";

type GameStats = components["schemas"]["GameStats"];

export type GameStatus = NonNullable<components["schemas"]["GameResponse"]["status"]>;

export const gameStatuses: {
  status: GameStatus;
  label: string;
  dot: string;
  stat: keyof GameStats;
}[] = [
  { status: "PLAYING", label: "Playing", dot: "bg-status-playing", stat: "playing" },
  { status: "BACKLOG", label: "Backlog", dot: "bg-status-backlog", stat: "backlog" },
  { status: "WISHLIST", label: "Wishlist", dot: "bg-status-wishlist", stat: "wishlisted" },
  { status: "COMPLETED", label: "Completed", dot: "bg-status-completed", stat: "completed" },
  { status: "ONLINE", label: "Online", dot: "bg-status-online", stat: "online" },
  { status: "DROPPED", label: "Dropped", dot: "bg-status-dropped", stat: "dropped" },
];
