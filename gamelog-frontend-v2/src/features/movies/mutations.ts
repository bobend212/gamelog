import { type InfiniteData, useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { api, ensureOk, unwrap } from "@/api/client";
import type { MovieListItem, MoviePage } from "./types";

export function useRemoveMovie() {
  const queryClient = useQueryClient();

  return (movie: Pick<MovieListItem, "id" | "title">) => {
    let undone = false;
    let committed = false;
    const refresh = () => queryClient.invalidateQueries({ queryKey: ["movies"] });
    const commit = async () => {
      if (undone || committed) return;
      committed = true;
      try {
        await ensureOk(
          api.DELETE("/api/movies/{movieId}", { params: { path: { movieId: movie.id } } }),
        );
      } catch {
        toast.error(`Could not remove ${movie.title}.`);
      }
      await refresh();
    };

    queryClient.setQueriesData<InfiniteData<MoviePage>>(
      { queryKey: ["movies", "watchlist"] },
      (data) =>
        data
          ? {
              ...data,
              pages: data.pages.map((p) => ({
                ...p,
                content: p.content.filter((m) => m.id !== movie.id),
              })),
            }
          : data,
    );
    queryClient.setQueriesData<MoviePage>({ queryKey: ["movies", "upcoming"] }, (data) =>
      data ? { ...data, content: data.content.filter((m) => m.id !== movie.id) } : data,
    );
    toast(`${movie.title} removed from your watchlist`, {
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

export function useAddMovie() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (tmdbId: number) =>
      unwrap(api.POST("/api/movies/{tmdbId}", { params: { path: { tmdbId } } })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["movies"] }),
    onError: (error) => {
      toast.error(error.message);
    },
  });
}

export function useUndoAddMovie() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (id: number) =>
      ensureOk(api.DELETE("/api/movies/{movieId}", { params: { path: { movieId: id } } })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["movies"] }),
    onError: () => {
      toast.error("Could not undo. Remove the movie from its page instead.");
    },
  });
}

export function useRefreshMovie(movieId: number) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: () =>
      unwrap(api.PATCH("/api/sync/movies/{movieId}", { params: { path: { movieId } } })),
    onSuccess: (result) => {
      toast(
        result.fieldChanges.length === 0
          ? "Already up to date with TMDB"
          : `Updated ${result.fieldChanges.map((change) => change.fieldName).join(", ")}`,
      );
      return queryClient.invalidateQueries({ queryKey: ["movies"] });
    },
    onError: () => {
      toast.error("Could not refresh from TMDB. Try again.");
    },
  });
}
