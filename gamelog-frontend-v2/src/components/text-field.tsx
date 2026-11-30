import { type ComponentProps, useId } from "react";
import { Input } from "@/components/ui/input";

export const fieldLabelClass =
  "flex flex-col gap-2 text-[13px] font-semibold text-muted-foreground";

export function TextField({
  label,
  error,
  ...inputProps
}: { label: string; error: string | null } & ComponentProps<typeof Input>) {
  const errorId = useId();
  return (
    <div className="flex flex-col gap-2">
      <label className={fieldLabelClass}>
        {label}
        <Input
          className="h-10 text-foreground"
          aria-invalid={error !== null}
          aria-describedby={error ? errorId : undefined}
          {...inputProps}
        />
      </label>
      {error && (
        <span id={errorId} className="text-xs font-medium text-destructive">
          {error}
        </span>
      )}
    </div>
  );
}
