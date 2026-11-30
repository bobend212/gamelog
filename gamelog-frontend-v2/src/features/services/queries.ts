import { queryOptions, useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { api, ensureOk, unwrap } from "@/api/client";
import type { components } from "@/api/schema";

export type StreamingService = components["schemas"]["VodProviderSubscriptionResponse"];

const servicesKey = ["vod-providers"];

export const servicesQuery = queryOptions({
  queryKey: servicesKey,
  queryFn: () => unwrap(api.GET("/api/vod-providers")),
});

export function useSetSubscribed() {
  const queryClient = useQueryClient();
  const setLocally = (id: number, subscribed: boolean) =>
    queryClient.setQueryData<StreamingService[]>(servicesKey, (services) =>
      services?.map((service) => (service.id === id ? { ...service, subscribed } : service)),
    );

  return useMutation({
    mutationFn: ({ id, subscribed }: { id: number; subscribed: boolean }) =>
      ensureOk(
        api.PATCH("/api/vod-providers/{id}", { params: { path: { id }, query: { subscribed } } }),
      ),
    onMutate: async ({ id, subscribed }) => {
      await queryClient.cancelQueries({ queryKey: servicesKey });
      setLocally(id, subscribed);
    },
    onError: (_error, { id, subscribed }) => {
      setLocally(id, !subscribed);
      toast.error("Could not save the change. Try again.");
    },
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ["movies"] });
      queryClient.invalidateQueries({ queryKey: ["tv-shows"] });
    },
  });
}
