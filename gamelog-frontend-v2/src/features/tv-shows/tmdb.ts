import { formatDate } from "@/lib/format";

export function formatEpisode(code: string) {
  return code.replace(":", "");
}

export function seasonOf(code: string) {
  return Number(code.slice(1, code.indexOf(":")));
}

export function nextEpisodeLine(show: {
  nextEpisode: string | null;
  nextEpisodeAired: boolean;
  nextEpisodeAirDate: string | null;
}) {
  if (!show.nextEpisode) return null;
  const next = `Next ${formatEpisode(show.nextEpisode)}`;
  if (show.nextEpisodeAired) return next;
  return `${next} · ${show.nextEpisodeAirDate ? `airs ${formatDate(show.nextEpisodeAirDate)}` : "date TBA"}`;
}
