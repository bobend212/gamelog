import { Link, type LinkProps, Outlet } from "@tanstack/react-router";
import { Film, Gamepad2, type LucideIcon, Tv } from "lucide-react";
import { Toaster } from "@/components/ui/sonner";
import { Brand } from "./brand";

type Section = { to: LinkProps["to"]; label: string; icon: LucideIcon };

const sections: Section[] = [
  { to: "/games", label: "Games", icon: Gamepad2 },
  { to: "/tv-shows", label: "TV shows", icon: Tv },
  { to: "/movies", label: "Movies", icon: Film },
];

const gamePages: { to: LinkProps["to"]; label: string; exact: boolean }[] = [
  { to: "/games", label: "Overview", exact: true },
  { to: "/games/library", label: "Library", exact: false },
];

export function AppShell() {
  return (
    <div className="min-h-dvh md:flex">
      <aside className="sticky top-0 hidden h-dvh w-60 shrink-0 flex-col gap-6 border-r border-sidebar-border bg-sidebar px-3.5 py-5 md:flex">
        <Brand />
        <nav aria-label="Main" className="flex flex-col gap-0.5">
          {sections.map(({ to, label, icon: Icon }) => (
            <div key={label} className="flex flex-col gap-0.5">
              <Link
                to={to}
                className="flex min-h-10 items-center gap-3 rounded-lg px-3 text-sm font-medium text-muted-foreground hover:bg-accent hover:text-foreground data-[status=active]:text-foreground"
              >
                <Icon className="size-[18px]" aria-hidden />
                {label}
              </Link>
              {to === "/games" &&
                gamePages.map((page) => (
                  <Link
                    key={page.label}
                    to={page.to}
                    activeOptions={{ exact: page.exact }}
                    className="flex min-h-9 items-center rounded-lg pl-[42px] text-[13.5px] font-medium text-muted-foreground hover:bg-accent hover:text-foreground data-[status=active]:bg-accent data-[status=active]:text-foreground"
                  >
                    {page.label}
                  </Link>
                ))}
            </div>
          ))}
        </nav>
        <p className="mt-auto px-1 text-xs leading-relaxed text-muted-foreground">
          Game data by IGDB, movies and TV by TMDB
        </p>
      </aside>

      <header className="sticky top-0 z-30 flex h-14 items-center border-b border-sidebar-border bg-background/90 px-3 backdrop-blur md:hidden">
        <Brand />
      </header>

      <main className="min-w-0 flex-1 pb-24 md:pb-0">
        <Outlet />
      </main>

      <nav
        aria-label="Main"
        className="fixed inset-x-0 bottom-0 z-30 grid grid-cols-3 border-t border-sidebar-border bg-background/95 pb-[env(safe-area-inset-bottom)] backdrop-blur md:hidden"
      >
        {sections.map(({ to, label, icon: Icon }) => (
          <Link
            key={label}
            to={to}
            className="flex min-h-16 flex-col items-center justify-center gap-1 text-xs font-medium text-muted-foreground data-[status=active]:text-primary"
          >
            <Icon className="size-5" aria-hidden />
            {label}
          </Link>
        ))}
      </nav>

      <Toaster position="bottom-right" mobileOffset={{ bottom: 84 }} />
    </div>
  );
}
