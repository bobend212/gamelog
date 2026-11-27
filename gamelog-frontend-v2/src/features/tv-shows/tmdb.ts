export function tmdbImage(path: string, size: "w92" | "w342" | "w500") {
  return `https://image.tmdb.org/t/p/${size}${path}`;
}

export function parseProvider(value: string) {
  const [logo = "", ...name] = value.split(";");
  return { logo, name: name.join(";") || logo };
}

export function formatEpisode(code: string) {
  return code.replace(":", "");
}
