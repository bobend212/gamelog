import { useQuery } from "@tanstack/react-query";
import { Link, type LinkProps, Outlet } from "@tanstack/react-router";
import {
  Film,
  Gamepad2,
  type LucideIcon,
  MonitorPlay,
  Search,
  ShieldCheck,
  Tv,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Toaster } from "@/components/ui/sonner";
import { AddProvider, useOpenAdd } from "@/features/add/add-dialog";
import { currentUserQuery } from "@/features/auth/queries";
import { HeaderUserMenu, SidebarUser } from "@/features/auth/user-menu";
import { Brand } from "./brand";
import { LanguageToggle } from "./language-toggle";
import { Kbd, modKey, SidebarFooter } from "./sidebar-footer";

type SubPage = { to: LinkProps["to"]; label: string; exact: boolean };
type Section = { to: LinkProps["to"]; label: string; icon: LucideIcon; pages: SubPage[] };

const sections: Section[] = [
  {
    to: "/games",
    label: "Games",
    icon: Gamepad2,
    pages: [
      { to: "/games", label: "Overview", exact: true },
      { to: "/games/library", label: "Library", exact: false },
    ],
  },
  {
    to: "/tv-shows",
    label: "TV shows",
    icon: Tv,
    pages: [
      { to: "/tv-shows", label: "Overview", exact: true },
      { to: "/tv-shows/library", label: "Library", exact: false },
    ],
  },
  { to: "/movies", label: "Movies", icon: Film, pages: [] },
  { to: "/services", label: "Services", icon: MonitorPlay, pages: [] },
];

const adminSection: Section = { to: "/admin", label: "Admin", icon: ShieldCheck, pages: [] };

export function AppShell() {
  return (
    <AddProvider>
      <Shell />
    </AddProvider>
  );
}

function Shell() {
  const openAdd = useOpenAdd();
  const { data: user } = useQuery(currentUserQuery);
  const navSections = user?.role === "ADMIN" ? [...sections, adminSection] : sections;

  return (
    <div className="min-h-dvh md:flex">
      <aside className="sticky top-0 hidden h-dvh w-60 shrink-0 flex-col gap-5 border-r border-sidebar-border bg-sidebar px-3.5 py-5 md:flex">
        <Brand />
        <button
          type="button"
          onClick={() => openAdd()}
          className="flex min-h-10 cursor-pointer items-center gap-2.5 rounded-lg border bg-background/60 px-3 text-[13.5px] text-muted-foreground outline-ring hover:text-foreground focus-visible:outline-2"
        >
          <Search className="size-4" aria-hidden />
          <span className="flex-1 text-left">Search and add</span>
          <span className="flex gap-1">
            <Kbd>{modKey}</Kbd>
            <Kbd>K</Kbd>
          </span>
        </button>
        <div className="-mx-3.5 flex min-h-0 flex-1 flex-col gap-5 overflow-y-auto px-3.5 [scrollbar-width:thin]">
          <nav aria-label="Main" className="flex flex-col gap-0.5">
            {navSections.map(({ to, label, icon: Icon, pages }) => (
              <div key={label} className="flex flex-col gap-0.5">
                <Link
                  to={to}
                  className="flex min-h-10 items-center gap-3 rounded-lg px-3 text-sm font-medium text-muted-foreground hover:bg-accent hover:text-foreground data-[status=active]:text-foreground"
                >
                  <Icon className="size-[18px]" aria-hidden />
                  {label}
                </Link>
                {pages.map((page) => (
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
          <SidebarFooter />
        </div>
        <SidebarUser />
      </aside>

      <header className="sticky top-0 z-30 flex h-14 items-center justify-between border-b border-sidebar-border bg-background/90 px-3 backdrop-blur md:hidden">
        <Brand />
        <div className="flex items-center gap-1">
          <LanguageToggle compact />
          <Button
            variant="ghost"
            size="icon-lg"
            aria-label="Search and add"
            onClick={() => openAdd()}
          >
            <Search aria-hidden />
          </Button>
          <HeaderUserMenu />
        </div>
      </header>

      <main className="min-w-0 flex-1 pb-24 md:pb-0">
        <Outlet />
      </main>

      <nav
        aria-label="Main"
        className="fixed inset-x-0 bottom-0 z-30 grid grid-cols-4 border-t border-sidebar-border bg-background/95 pb-[env(safe-area-inset-bottom)] backdrop-blur md:hidden"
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
