import { FilterChipsWithMore } from "@/components/filter-chips";
import type { MovieGenre } from "./types";

const ALL = "ALL";
const TOP_GENRES = 8;

export function GenreFilter({
  genres,
  value,
  onChange,
}: {
  genres: MovieGenre[];
  value: number | undefined;
  onChange: (genre: number | undefined) => void;
}) {
  const top = genres.slice(0, TOP_GENRES);
  const selected =
    value === undefined || top.some((genre) => genre.id === value)
      ? undefined
      : (genres.find((genre) => genre.id === value) ?? {
          id: value,
          name: "Selected genre",
          count: 0,
        });
  const chips = selected ? [...top, selected] : top;
  const more = genres.filter((genre) => !chips.includes(genre));
  const toOption = (genre: MovieGenre) => ({
    value: String(genre.id),
    label: genre.name,
    count: genre.count,
  });

  return (
    <FilterChipsWithMore
      label="Genre"
      moreLabel="More genres"
      value={value === undefined ? ALL : String(value)}
      onChange={(genre) => onChange(genre === ALL ? undefined : Number(genre))}
      options={[{ value: ALL, label: "All" }, ...chips.map(toOption)]}
      more={more.map(toOption)}
    />
  );
}
