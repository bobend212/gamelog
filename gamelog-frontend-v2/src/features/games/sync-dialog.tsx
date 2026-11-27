import { useMutation, useQueryClient } from "@tanstack/react-query";
import { RefreshCw } from "lucide-react";
import { useState } from "react";
import { api, unwrap } from "@/api/client";
import type { components } from "@/api/schema";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { gameStatuses, isGameStatus, statusMeta } from "./status";
import type { GameStatus } from "./types";

type SyncResponse = components["schemas"]["SyncResponse"];

export function SyncDialog() {
  const queryClient = useQueryClient();
  const [scope, setScope] = useState<GameStatus | "ALL">("ALL");
  const sync = useMutation({
    mutationFn: (syncScope: GameStatus | "ALL") =>
      syncScope === "ALL"
        ? unwrap(api.PATCH("/api/sync/games/all"))
        : unwrap(api.PATCH("/api/sync/games", { params: { query: { status: syncScope } } })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["games"] }),
  });
  const scopeLabel = scope === "ALL" ? "all games" : statusMeta[scope].label.toLowerCase();

  return (
    <Dialog onOpenChange={(open) => !open && sync.reset()}>
      <DialogTrigger asChild>
        <Button variant="outline" size="lg">
          <RefreshCw aria-hidden />
          Sync
        </Button>
      </DialogTrigger>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Sync with IGDB</DialogTitle>
          <DialogDescription>
            Refreshes titles, release dates and covers. Your ratings, notes and play time stay as
            they are.
          </DialogDescription>
        </DialogHeader>
        <div className="flex flex-wrap items-center gap-2.5">
          <Select
            value={scope}
            onValueChange={(v) => (v === "ALL" || isGameStatus(v)) && setScope(v)}
          >
            <SelectTrigger aria-label="Games to sync" className="h-10 min-w-40">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="ALL">All games</SelectItem>
              {gameStatuses.map((s) => (
                <SelectItem key={s.status} value={s.status}>
                  {s.label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Button size="lg" disabled={sync.isPending} onClick={() => sync.mutate(scope)}>
            <RefreshCw className={sync.isPending ? "animate-spin" : undefined} aria-hidden />
            {sync.isPending ? "Syncing..." : `Sync ${scopeLabel}`}
          </Button>
        </div>
        <div aria-live="polite">
          {sync.isSuccess && <SyncResult result={sync.data} />}
          {sync.isError && (
            <p role="alert" className="text-sm text-destructive">
              Sync failed: {sync.error.message}
            </p>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}

function SyncResult({ result }: { result: SyncResponse }) {
  return (
    <div className="flex flex-col gap-3">
      <p className="text-sm font-medium">
        Checked {result.itemsProcessed} {result.itemsProcessed === 1 ? "game" : "games"},{" "}
        {result.itemsUpdated} updated.
      </p>
      {result.fieldChanges.length > 0 && (
        <ul className="max-h-64 overflow-y-auto rounded-xl border text-[13px]">
          {result.fieldChanges.map((change) => (
            <li
              key={`${change.title}-${change.fieldName}`}
              className="flex flex-col gap-0.5 border-t px-3.5 py-2.5 first:border-t-0"
            >
              <span className="font-semibold">{change.title}</span>
              <span className="text-muted-foreground">
                {change.fieldName}: {change.oldValue ?? "empty"} → {change.newValue ?? "empty"}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
