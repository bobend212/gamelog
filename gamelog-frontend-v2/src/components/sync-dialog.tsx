import { useMutation, useQueryClient } from "@tanstack/react-query";
import { RefreshCw } from "lucide-react";
import { useState } from "react";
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

export type SyncResponse = components["schemas"]["SyncResponse"];

export function SyncDialog<T extends string>({
  source,
  description,
  noun,
  first,
  options,
  queryKey,
  sync,
}: {
  source: string;
  description: string;
  noun: { one: string; many: string };
  first?: { value: T; label: string };
  options: { value: T; label: string }[];
  queryKey: string[];
  sync: (scope: T | "ALL") => Promise<SyncResponse>;
}) {
  const queryClient = useQueryClient();
  const [scope, setScope] = useState<T | "ALL">(first?.value ?? "ALL");
  const choices = first ? [first, ...options] : options;
  const mutation = useMutation({
    mutationFn: sync,
    onSuccess: () => queryClient.invalidateQueries({ queryKey }),
  });
  const selected = choices.find((option) => option.value === scope);
  const scopeLabel = selected ? selected.label.toLowerCase() : `all ${noun.many}`;
  const manyTitle = noun.many.charAt(0).toUpperCase() + noun.many.slice(1);

  return (
    <Dialog onOpenChange={(open) => !open && mutation.reset()}>
      <DialogTrigger asChild>
        <Button variant="outline" size="lg" aria-label={`Sync ${noun.many}`}>
          <RefreshCw aria-hidden />
          Sync
        </Button>
      </DialogTrigger>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Sync with {source}</DialogTitle>
          <DialogDescription>{description}</DialogDescription>
        </DialogHeader>
        <div className="flex flex-wrap items-center gap-2.5">
          {options.length > 0 && (
            <Select
              value={scope}
              onValueChange={(value) =>
                setScope(choices.find((option) => option.value === value)?.value ?? "ALL")
              }
            >
              <SelectTrigger aria-label={`${manyTitle} to sync`} className="h-10 min-w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {first && <SelectItem value={first.value}>{first.label}</SelectItem>}
                <SelectItem value="ALL">All {noun.many}</SelectItem>
                {options.map((option) => (
                  <SelectItem key={option.value} value={option.value}>
                    {option.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          )}
          <Button size="lg" disabled={mutation.isPending} onClick={() => mutation.mutate(scope)}>
            <RefreshCw className={mutation.isPending ? "animate-spin" : undefined} aria-hidden />
            {mutation.isPending ? "Syncing..." : `Sync ${scopeLabel}`}
          </Button>
        </div>
        <div aria-live="polite">
          {mutation.isSuccess && <SyncResult result={mutation.data} noun={noun} />}
          {mutation.isError && (
            <p role="alert" className="text-sm text-destructive">
              Sync failed: {mutation.error.message}
            </p>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}

function SyncResult({
  result,
  noun,
}: {
  result: SyncResponse;
  noun: { one: string; many: string };
}) {
  return (
    <div className="flex flex-col gap-3">
      <p className="text-sm font-medium">
        Checked {result.itemsProcessed} {result.itemsProcessed === 1 ? noun.one : noun.many},{" "}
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
                {change.fieldName}: {change.oldValue || "empty"} → {change.newValue || "empty"}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
