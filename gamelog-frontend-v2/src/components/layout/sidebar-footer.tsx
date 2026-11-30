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

const shortcuts = [
  { keys: [modKey, "K"], label: "Search and add" },
  { keys: ["Esc"], label: "Close a panel" },
];

export function SidebarFooter() {
  return (
    <div className="mt-auto flex flex-col gap-4">
      <section aria-labelledby="language-title" className="flex flex-col gap-2 px-1">
        <h2
          id="language-title"
          className="text-[11px] font-semibold tracking-wider text-muted-foreground uppercase"
        >
          Language
        </h2>
        <LanguageToggle />
        <p className="text-xs leading-relaxed text-muted-foreground">
          Movie and TV titles, overviews and release dates.
        </p>
      </section>
      <section aria-labelledby="shortcuts-title" className="flex flex-col gap-2 px-1">
        <h2
          id="shortcuts-title"
          className="text-[11px] font-semibold tracking-wider text-muted-foreground uppercase"
        >
          Shortcuts
        </h2>
        <dl className="flex flex-col gap-1.5 text-[13px]">
          {shortcuts.map((shortcut) => (
            <div key={shortcut.label} className="flex items-center justify-between gap-3">
              <dt className="text-muted-foreground">{shortcut.label}</dt>
              <dd className="flex gap-1">
                {shortcut.keys.map((key) => (
                  <Kbd key={key}>{key}</Kbd>
                ))}
              </dd>
            </div>
          ))}
        </dl>
      </section>
      <section
        aria-labelledby="sources-title"
        className="flex flex-col gap-1.5 rounded-xl border bg-card/60 p-3 text-xs leading-relaxed text-muted-foreground"
      >
        <h2 id="sources-title" className="font-semibold text-foreground/80">
          Data sources
        </h2>
        <p>
          Games from{" "}
          <a
            href="https://www.igdb.com"
            target="_blank"
            rel="noreferrer"
            className="font-medium text-foreground hover:underline"
          >
            IGDB
          </a>
          , TV shows and movies from{" "}
          <a
            href="https://www.themoviedb.org"
            target="_blank"
            rel="noreferrer"
            className="font-medium text-foreground hover:underline"
          >
            TMDB
          </a>
          .
        </p>
        <p>This app uses the TMDB API but is not endorsed or certified by TMDB.</p>
      </section>
    </div>
  );
}
