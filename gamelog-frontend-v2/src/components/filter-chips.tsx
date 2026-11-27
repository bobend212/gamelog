import { cn } from "cn";
import type { ReactNode } from "react";

export type FilterChip<T extends string> = {
  value: T;
  label: string;
  dot?: string;
  icon?: ReactNode;
  count?: number;
};

export function FilterChips<T extends string>({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: FilterChip<T>[];
  value: T;
  onChange: (value: T) => void;
}) {
  return (
    <fieldset
      aria-label={label}
      className="-mx-1 flex min-w-0 gap-2 overflow-x-auto px-1 pb-1 [scrollbar-width:thin]"
    >
      {options.map((option) => {
        const active = option.value === value;
        return (
          <button
            key={option.value}
            type="button"
            aria-pressed={active}
            onClick={() => onChange(option.value)}
            className={cn(
              "flex min-h-10 shrink-0 cursor-pointer items-center gap-2 rounded-full border px-3.5 text-[13.5px] font-semibold outline-ring transition-colors focus-visible:outline-2",
              active
                ? "border-foreground bg-foreground text-background"
                : "text-muted-foreground hover:border-muted-foreground/50 hover:text-foreground",
            )}
          >
            {option.dot && <span className={cn("size-2 rounded-full", option.dot)} aria-hidden />}
            {option.icon}
            {option.label}
            {option.count != null && (
              <span className={cn("text-xs tabular-nums", active ? "opacity-70" : "opacity-80")}>
                {option.count}
              </span>
            )}
          </button>
        );
      })}
    </fieldset>
  );
}
