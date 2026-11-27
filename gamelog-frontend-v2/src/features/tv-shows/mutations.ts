import { type InfiniteData, useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { api, ensureOk, unwrap } from "@/api/client";
import type { Season, TrackingType, TVShow, TVShowPage } from "./types";

export function useShowEditor(showId: number) {
  const queryClient = useQueryClient();
  const mutationKey = ["tv-show", showId];
  const detailsKey = ["tv-shows", "details", showId];

  const mutation = useMutation({
    mutationKey,
    scope: { id: `tv-show-${showId}` },
    mutationFn: (request: () => Promise<void>) => request(),
    onSettled: () => {
      if (queryClient.isMutating({ mutationKey }) <= 1) {
        queryClient.invalidateQueries({ queryKey: ["tv-shows"] });
      }
    },
    onError: () => {
      toast.error("Could not save the change. Try again.");
    },
  });

  const update = (change: (show: TVShow) => TVShow, request: () => Promise<void>) => {
    queryClient.setQueryData<TVShow>(detailsKey, (show) => (show ? change(show) : show));
    mutation.mutate(request);
  };

  const updateSeason = (season: Season, patch: Partial<Season>, request: () => Promise<void>) =>
    update(
      (show) => ({
        ...show,
        seasons: show.seasons.map((s) => (s.id === season.id ? { ...s, ...patch } : s)),
      }),
      request,
    );

  return {
    setWatched: (season: Season, count: number) =>
      updateSeason(season, { watchedCount: count }, () =>
        ensureOk(
          api.PATCH("/api/tv-shows/season/{seasonId}/watched", {
            params: { path: { seasonId: season.id }, query: { count } },
          }),
        ),
      ),
    rateSeason: (season: Season, rating: number | null) =>
      updateSeason(season, { rating }, () =>
        ensureOk(
          api.PATCH("/api/tv-shows/season/{seasonId}/rate", {
            params: { path: { seasonId: season.id }, query: rating == null ? {} : { rating } },
          }),
        ),
      ),
    setTracking: (trackingType: TrackingType) =>
      update(
        (show) => ({ ...show, trackingType }),
        () =>
          ensureOk(
            api.PATCH("/api/tv-shows/{tvShowId}", {
              params: { path: { tvShowId: showId }, query: { trackingType } },
            }),
          ),
      ),
  };
}

export function useRemoveTVShow() {
  const queryClient = useQueryClient();

  return (show: Pick<TVShow, "id" | "name">) => {
    let undone = false;
    let committed = false;
    const refresh = () => queryClient.invalidateQueries({ queryKey: ["tv-shows"] });
    const commit = async () => {
      if (undone || committed) return;
      committed = true;
      try {
        await ensureOk(
          api.DELETE("/api/tv-shows/{tvShowId}", { params: { path: { tvShowId: show.id } } }),
        );
      } catch {
        toast.error(`Could not remove ${show.name}.`);
      }
      await refresh();
    };

    queryClient.setQueriesData<InfiniteData<TVShowPage>>(
      { queryKey: ["tv-shows", "library"] },
      (data) =>
        data
          ? {
              ...data,
              pages: data.pages.map((p) => ({
                ...p,
                content: p.content.filter((s) => s.id !== show.id),
              })),
            }
          : data,
    );
    toast(`${show.name} removed`, {
      action: {
        label: "Undo",
        onClick: () => {
          undone = true;
          refresh();
        },
      },
      onAutoClose: commit,
      onDismiss: commit,
    });
  };
}

export function useAddTVShow() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ tmdbId, trackingType }: { tmdbId: number; trackingType: TrackingType }) =>
      unwrap(
        api.POST("/api/tv-shows/{tmdbId}", {
          params: { path: { tmdbId }, query: { trackingType } },
        }),
      ),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["tv-shows"] }),
    onError: (error) => {
      toast.error(error.message);
    },
  });
}

export function useUndoAddTVShow() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (id: number) =>
      ensureOk(api.DELETE("/api/tv-shows/{tvShowId}", { params: { path: { tvShowId: id } } })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["tv-shows"] }),
    onError: () => {
      toast.error("Could not undo. Remove the show from its page instead.");
    },
  });
}
