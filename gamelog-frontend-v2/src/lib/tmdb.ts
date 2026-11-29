export function tmdbImage(path: string, size: "w92" | "w300" | "w342" | "w500") {
  return `https://image.tmdb.org/t/p/${size}${path}`;
}
