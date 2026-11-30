import { cn } from "cn";
import { statusMeta } from "./status";
import type { GameStatus } from "./types";

export function StatusBadge({ status, className }: { status: GameStatus; className?: string }) {
  const meta = statusMeta[status];
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold",
        meta.chip,
        className,
      )}
    >
      {meta.label}
    </span>
  );
}

export function CoverStatusBadge({ status }: { status: GameStatus }) {
  const meta = statusMeta[status];
  return (
    <span className="absolute top-2 left-2 inline-flex items-center gap-1.5 rounded-full bg-black/75 px-2.5 py-1 text-[11.5px] font-semibold text-white">
      <span className={cn("size-1.5 rounded-full", meta.dot)} aria-hidden />
      {meta.label}
    </span>
  );
}
