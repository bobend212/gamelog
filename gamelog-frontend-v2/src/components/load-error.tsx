import { Button } from "@/components/ui/button";

export function LoadError({ onRetry }: { onRetry: () => void }) {
  return (
    <div
      role="alert"
      className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-dashed p-5"
    >
      <div>
        <p className="font-medium">Could not load data</p>
        <p className="text-sm text-muted-foreground">
          Check that the backend is running, then try again.
        </p>
      </div>
      <Button variant="outline" size="lg" onClick={onRetry}>
        Try again
      </Button>
    </div>
  );
}
