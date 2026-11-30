import { useQuery } from "@tanstack/react-query";
import { Page, PageHeader } from "@/components/layout/page";
import { LoadError } from "@/components/load-error";
import { Panel } from "@/components/panel";
import { Skeleton } from "@/components/ui/skeleton";
import { Switch } from "@/components/ui/switch";
import { MAIN_PROVIDERS } from "@/components/vod-providers";
import { tmdbImage } from "@/lib/tmdb";
import { type StreamingService, servicesQuery, useSetSubscribed } from "./queries";

export function ServicesPage() {
  const { data, isPending, isError, refetch } = useQuery(servicesQuery);
  const main = MAIN_PROVIDERS.flatMap((id) => data?.filter((service) => service.id === id) ?? []);
  const more = (data ?? [])
    .filter((service) => !MAIN_PROVIDERS.includes(service.id))
    .sort((a, b) => a.name.localeCompare(b.name));

  return (
    <Page>
      <div className="flex flex-col gap-3">
        <PageHeader eyebrow="Streaming" title="My services" />
        <p className="max-w-prose text-sm text-muted-foreground">
          Turn on the services you pay for. Movies and TV shows then get a My services filter with
          only what you can watch on them.
        </p>
      </div>
      {isPending ? (
        <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
          <Skeleton className="h-72 rounded-2xl" />
          <Skeleton className="h-72 rounded-2xl" />
        </div>
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <div className="grid grid-cols-1 items-start gap-5 lg:grid-cols-2">
          <ServiceGroup
            title="Main services"
            description="The ones shown as filter chips"
            services={main}
          />
          <ServiceGroup
            title="More services"
            description="The rest, listed under More in the filters"
            services={more}
          />
        </div>
      )}
    </Page>
  );
}

function ServiceGroup({
  title,
  description,
  services,
}: {
  title: string;
  description: string;
  services: StreamingService[];
}) {
  const setSubscribed = useSetSubscribed();

  return (
    <Panel title={title} description={description}>
      <ul>
        {services.map((service) => (
          <li key={service.id} className="border-t first:border-t-0">
            <label className="flex min-h-14 cursor-pointer items-center gap-3.5 py-2.5">
              {service.logoPath ? (
                <img
                  src={tmdbImage(service.logoPath, "w92")}
                  alt=""
                  className="size-9 shrink-0 rounded-lg"
                />
              ) : (
                <span className="size-9 shrink-0 rounded-lg bg-muted" aria-hidden />
              )}
              <span className="min-w-0 flex-1 text-[14.5px] font-medium">{service.name}</span>
              <Switch
                checked={service.subscribed}
                onCheckedChange={(subscribed) =>
                  setSubscribed.mutate({ id: service.id, subscribed })
                }
              />
            </label>
          </li>
        ))}
      </ul>
    </Panel>
  );
}
