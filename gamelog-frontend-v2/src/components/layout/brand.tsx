import { Link } from "@tanstack/react-router";
import { LibraryBig } from "lucide-react";

export function Brand() {
  return (
    <Link to="/games" className="flex items-center gap-2.5 rounded-lg px-2 py-1">
      <span className="flex size-8 items-center justify-center rounded-[9px] bg-primary text-primary-foreground">
        <LibraryBig className="size-[18px]" aria-hidden />
      </span>
      <span className="font-heading text-[17px] font-bold tracking-tight">The Library</span>
    </Link>
  );
}
