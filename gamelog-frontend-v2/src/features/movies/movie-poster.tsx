import { cn } from "cn";
import { Film } from "lucide-react";
import { tmdbImage } from "@/lib/tmdb";

export function MoviePoster({
  path,
  size = "w342",
  className,
}: {
  path: string | null;
  size?: "w92" | "w342" | "w500";
  className?: string;
}) {
  if (!path) {
    return (
      <div
        className={cn(
          "flex aspect-[2/3] items-center justify-center rounded-lg bg-muted text-muted-foreground",
          className,
        )}
      >
        <Film className="size-1/3" aria-hidden />
      </div>
    );
  }

  return (
    <img
      src={tmdbImage(path, size)}
      alt=""
      loading="lazy"
      decoding="async"
      className={cn("aspect-[2/3] rounded-lg bg-muted object-cover", className)}
    />
  );
}

export function originalTitleOf(movie: { title: string; originalTitle: string | null }) {
  return movie.originalTitle && movie.originalTitle !== movie.title ? movie.originalTitle : null;
}
