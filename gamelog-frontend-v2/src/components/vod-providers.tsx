import { cn } from "cn";
import { CircleCheck } from "lucide-react";
import type { components } from "@/api/schema";
import { FilterChipsWithMore } from "@/components/filter-chips";
import { MY_SERVICES, type ProviderChoice } from "@/lib/search-params";
import { tmdbImage } from "@/lib/tmdb";

export type VodProvider = components["schemas"]["VodProviderResponse"];
export type VodProviderCount = components["schemas"]["VodProviderCountResponse"];

export const MAIN_PROVIDERS = [337, 8, 1899, 119, 1773, 350];

const SHORT_NAMES: Record<number, string> = {
  337: "Disney+",
  119: "Prime Video",
};

const ALL = "ALL";
const SHOWN_LOGOS = 3;

export function ProviderFilter({
  providers,
  value,
  onChange,
  myServices,
}: {
  providers: VodProviderCount[];
  value: ProviderChoice | undefined;
  onChange: (provider: ProviderChoice | undefined) => void;
  myServices?: { count: number | undefined };
}) {
  const main = MAIN_PROVIDERS.flatMap((id) => providers.filter((provider) => provider.id === id));
  const selected =
    value === undefined || value === MY_SERVICES || main.some((provider) => provider.id === value)
      ? undefined
      : (providers.find((provider) => provider.id === value) ?? {
          id: value,
          name: "Selected service",
          logoPath: null,
          count: 0,
        });
  const chips = selected ? [...main, selected] : main;
  const more = providers.filter((provider) => !chips.includes(provider));

  return (
    <FilterChipsWithMore
      label="Where to watch"
      moreLabel="More services"
      value={value === undefined ? ALL : String(value)}
      onChange={(provider) =>
        onChange(
          provider === ALL ? undefined : provider === MY_SERVICES ? MY_SERVICES : Number(provider),
        )
      }
      options={[
        { value: ALL, label: "All" },
        ...(myServices
          ? [
              {
                value: MY_SERVICES,
                label: "My services",
                count: myServices.count,
                icon: <CircleCheck className="size-4" aria-hidden />,
              },
            ]
          : []),
        ...chips.map((provider) => ({
          value: String(provider.id),
          label: SHORT_NAMES[provider.id] ?? provider.name,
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
      more={more.map((provider) => ({
        value: String(provider.id),
        label: provider.name,
        count: provider.count,
      }))}
    />
  );
}

export function ProviderLogos({
  providers,
  className,
}: {
  providers: VodProvider[];
  className?: string;
}) {
  if (providers.length === 0) {
    return null;
  }
  const rank = (id: number) => {
    const index = MAIN_PROVIDERS.indexOf(id);
    return index === -1 ? MAIN_PROVIDERS.length : index;
  };
  const sorted = [...providers].sort((a, b) => rank(a.id) - rank(b.id));
  return (
    <span className={cn("absolute bottom-2 left-2 flex items-center gap-1", className)}>
      {sorted
        .slice(0, SHOWN_LOGOS)
        .map((provider) =>
          provider.logoPath ? (
            <img
              key={provider.id}
              src={tmdbImage(provider.logoPath, "w92")}
              alt=""
              className="size-6 rounded-md ring-1 ring-black/40"
            />
          ) : null,
        )}
      {sorted.length > SHOWN_LOGOS && (
        <span className="flex h-6 items-center rounded-md bg-black/75 px-1.5 text-[11px] font-semibold text-white">
          +{sorted.length - SHOWN_LOGOS}
        </span>
      )}
      <span className="sr-only">On {sorted.map((p) => p.name).join(", ")}</span>
    </span>
  );
}
