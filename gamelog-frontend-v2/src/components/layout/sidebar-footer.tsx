import type { ReactNode } from "react";
import { LanguageToggle } from "./language-toggle";

export const modKey = /Mac|iPhone|iPad/.test(navigator.userAgent) ? "⌘" : "Ctrl";

export function Kbd({ children }: { children: ReactNode }) {
  return (
    <kbd className="inline-flex h-5 min-w-5 items-center justify-center rounded border bg-background px-1 font-sans text-[11px] font-medium text-muted-foreground">
      {children}
    </kbd>
  );
}

const sourceLink = "text-foreground/80 hover:underline";

export function SidebarFooter() {
  return (
    <div className="mt-auto flex flex-col gap-3 px-1">
      <div className="flex items-center justify-between gap-3">
        <span className="text-[13px] font-medium text-muted-foreground">Language</span>
        <LanguageToggle compact />
      </div>
      <p className="text-[11px] leading-snug text-muted-foreground">
        Data from{" "}
        <a href="https://www.igdb.com" target="_blank" rel="noreferrer" className={sourceLink}>
          IGDB
        </a>{" "}
        and{" "}
        <a
          href="https://www.themoviedb.org"
          target="_blank"
          rel="noreferrer"
          className={sourceLink}
        >
          TMDB
        </a>
        . This app uses the TMDB API but is not endorsed or certified by TMDB.
      </p>
    </div>
  );
}
