import {
  type InfiniteData,
  type QueryClient,
  useMutation,
  useQueryClient,
} from "@tanstack/react-query";
import { toast } from "sonner";
import { api, ensureOk, unwrap } from "@/api/client";
import type { Game, GameDetails, GamePage, GameStatus, GameUpdate } from "./types";

function updateLibraryPages(queryClient: QueryClient, change: (games: Game[]) => Game[]) {
  queryClient.setQueriesData<InfiniteData<GamePage>>({ queryKey: ["games", "library"] }, (data) =>
    data ? { ...data, pages: data.pages.map((p) => ({ ...p, content: change(p.content) })) } : data,
  );
  queryClient.setQueryData<GamePage>(["games", "playing"], (data) =>
    data ? { ...data, content: change(data.content) } : data,
  );
}

export function useUpdateGame() {
  const queryClient = useQueryClient();

  return useMutation({
    scope: { id: "game-update" },
    mutationFn: ({ id, patch }: { id: number; patch: GameUpdate }) =>
      unwrap(api.PATCH("/api/games/{id}", { params: { path: { id } }, body: patch })),
    onSuccess: (game) => {
      updateLibraryPages(queryClient, (games) => games.map((g) => (g.id === game.id ? game : g)));
      queryClient.setQueryData<GameDetails>(["games", "details", game.id], (data) =>
        data ? { ...data, game } : data,
      );
      queryClient.invalidateQueries({ queryKey: ["games", "dashboard"] });
      queryClient.invalidateQueries({ queryKey: ["games", "playing"] });
      queryClient.invalidateQueries({ queryKey: ["games", "wishlist"] });
    },
    onError: () => {
      toast.error("Could not save the change. Try again.");
    },
  });
}

export function useQuickUpdate() {
  const update = useUpdateGame();

  return (game: Game, patch: GameUpdate, message: string, undo: GameUpdate) =>
    update.mutate(
      { id: game.id, patch },
      {
        onSuccess: () =>
          toast(message, {
            action: { label: "Undo", onClick: () => update.mutate({ id: game.id, patch: undo }) },
          }),
      },
    );
}

export function useAddGame() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ externalId, status }: { externalId: number; status: GameStatus }) =>
      unwrap(
        api.POST("/api/games/{externalId}", {
          params: { path: { externalId }, query: { gameStatus: status } },
        }),
      ),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["games"] }),
    onError: (error) => {
      toast.error(error.message);
    },
  });
}

export function useUndoAdd() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (id: number) =>
      ensureOk(api.DELETE("/api/games/{id}", { params: { path: { id } } })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["games"] }),
    onError: () => {
      toast.error("Could not undo. Remove the game from its page instead.");
    },
  });
}

export function useRemoveGame() {
  const queryClient = useQueryClient();

  return (game: Game) => {
    let undone = false;
    let committed = false;
    const refresh = () => queryClient.invalidateQueries({ queryKey: ["games"] });
    const commit = async () => {
      if (undone || committed) return;
      committed = true;
      try {
        await ensureOk(api.DELETE("/api/games/{id}", { params: { path: { id: game.id } } }));
      } catch {
        toast.error(`Could not remove ${game.title}.`);
      }
      await refresh();
    };

    updateLibraryPages(queryClient, (games) => games.filter((g) => g.id !== game.id));
    toast(`${game.title} removed`, {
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
