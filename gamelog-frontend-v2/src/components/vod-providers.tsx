import type { components } from "@/api/schema";
import { FilterChips } from "@/components/filter-chips";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { parseProvider, tmdbImage } from "@/lib/tmdb";

export type VodProvider = components["schemas"]["VodProviderResponse"];

const MAIN_PROVIDERS = [
  "Disney Plus",
  "Netflix",
  "HBO Max",
  "Amazon Prime Video",
  "SkyShowtime",
  "Apple TV",
];

const SHORT_NAMES: Record<string, string> = {
  "Disney Plus": "Disney+",
  "Amazon Prime Video": "Prime Video",
};

const ALL = "ALL";
const SHOWN_LOGOS = 3;

export function ProviderFilter({
  providers,
  value,
  onChange,
}: {
  providers: VodProvider[];
  value: string;
  onChange: (provider: string | undefined) => void;
}) {
  const main = MAIN_PROVIDERS.flatMap((name) =>
    providers.filter((provider) => provider.name === name),
  );
  const selected =
    value === "" || main.some((provider) => provider.name === value)
      ? undefined
      : (providers.find((provider) => provider.name === value) ?? {
          name: value,
          logoPath: null,
          count: 0,
        });
  const chips = selected ? [...main, selected] : main;
  const more = providers.filter((provider) => !chips.includes(provider));

  return (
    <div className="flex min-w-0 items-start gap-2">
      <FilterChips
        label="Where to watch"
        value={value || ALL}
        onChange={(provider) => onChange(provider === ALL ? undefined : provider)}
        options={[
          { value: ALL, label: "All" },
          ...chips.map((provider) => ({
            value: provider.name,
            label: SHORT_NAMES[provider.name] ?? provider.name,
            count: provider.count,
            icon: provider.logoPath ? (
              <img
                src={tmdbImage(provider.logoPath, "w92")}
                alt=""
                className="-ml-1.5 size-6 rounded-full"
              />
            ) : undefined,
          })),
        ]}
      />
      {more.length > 0 && (
        <Select value="" onValueChange={onChange}>
          <SelectTrigger
            aria-label="More services"
            className="h-10! shrink-0 rounded-full px-3.5 text-[13.5px] font-semibold text-muted-foreground"
          >
            <SelectValue placeholder="More" />
          </SelectTrigger>
          <SelectContent>
            {more.map((provider) => (
              <SelectItem key={provider.name} value={provider.name}>
                {provider.name} · {provider.count}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      )}
    </div>
  );
}

export function ProviderLogos({ providers }: { providers: string[] }) {
  if (providers.length === 0) {
    return null;
  }
  const rank = (name: string) => {
    const index = MAIN_PROVIDERS.indexOf(name);
    return index === -1 ? MAIN_PROVIDERS.length : index;
  };
  const parsed = providers.map(parseProvider).sort((a, b) => rank(a.name) - rank(b.name));
  return (
    <span className="absolute bottom-2 left-2 flex items-center gap-1">
      {parsed.slice(0, SHOWN_LOGOS).map((provider) => (
        <img
          key={provider.name}
          src={tmdbImage(provider.logo, "w92")}
          alt=""
          className="size-6 rounded-md ring-1 ring-black/40"
        />
      ))}
      {parsed.length > SHOWN_LOGOS && (
        <span className="flex h-6 items-center rounded-md bg-black/75 px-1.5 text-[11px] font-semibold text-white">
          +{parsed.length - SHOWN_LOGOS}
        </span>
      )}
      <span className="sr-only">On {parsed.map((p) => p.name).join(", ")}</span>
    </span>
  );
}
