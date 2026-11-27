export function formatEpisode(code: string) {
  return code.replace(":", "");
}

export function seasonOf(code: string) {
  return Number(code.slice(1, code.indexOf(":")));
}

export function hasAired(date: string | null, today: string) {
  return date != null && date <= today;
}
