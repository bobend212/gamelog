import { cn } from "cn";
import {
  type ContentLanguage,
  setContentLanguage,
  useContentLanguage,
} from "@/lib/content-language";

const options: { value: ContentLanguage; label: string; short: string }[] = [
  { value: "PL", label: "Polish", short: "PL" },
  { value: "ORIGINAL", label: "Original", short: "Orig" },
];

export function LanguageToggle({ compact = false }: { compact?: boolean }) {
  const language = useContentLanguage();

  return (
    <fieldset className="flex min-w-0 rounded-lg border bg-background/60 p-0.5">
      <legend className="sr-only">Language of movies and TV shows</legend>
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          aria-pressed={language === option.value}
          aria-label={compact ? option.label : undefined}
          onClick={() => setContentLanguage(option.value)}
          className={cn(
            "min-h-8 flex-1 cursor-pointer rounded-md px-2.5 text-[13px] font-medium text-muted-foreground outline-ring hover:text-foreground focus-visible:outline-2",
            language === option.value && "bg-accent text-foreground",
          )}
        >
          {compact ? option.short : option.label}
        </button>
      ))}
    </fieldset>
  );
}
