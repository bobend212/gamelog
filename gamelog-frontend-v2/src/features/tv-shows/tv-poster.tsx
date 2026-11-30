import { cn } from "cn";
import { Tv } from "lucide-react";
import { tmdbImage } from "@/lib/tmdb";

export function TVPoster({
  posterPath,
  size = "w342",
  className,
}: {
  posterPath: string | null;
  size?: "w92" | "w342" | "w500";
  className?: string;
}) {
  if (!posterPath) {
    return (
      <div
        className={cn(
          "flex aspect-[2/3] items-center justify-center rounded-lg bg-muted text-muted-foreground",
          className,
        )}
      >
        <Tv className="size-1/3" aria-hidden />
      </div>
    );
  }

  return (
    <img
      src={tmdbImage(posterPath, size)}
      alt=""
      loading="lazy"
      decoding="async"
      className={cn("aspect-[2/3] rounded-lg bg-muted object-cover", className)}
    />
  );
}

export function TrackingBadge({ label, chip }: { label: string; chip: string }) {
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold",
        chip,
      )}
    >
      {label}
    </span>
  );
}
