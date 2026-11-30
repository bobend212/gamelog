export function tmdbImage(path: string, size: "w92" | "w300" | "w342" | "w500" | "w780" | "w1280") {
  return `https://image.tmdb.org/t/p/${size}${path}`;
}
