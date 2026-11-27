import { Link, type LinkProps } from "@tanstack/react-router";

export function SectionNav({
  label,
  overview,
  library,
}: {
  label: string;
  overview: LinkProps["to"];
  library: LinkProps["to"];
}) {
  const className =
    "flex min-h-11 items-center border-b-2 border-transparent px-3 text-sm font-medium text-muted-foreground data-[status=active]:border-primary data-[status=active]:text-foreground";

  return (
    <nav aria-label={label} className="flex gap-1 border-b border-sidebar-border px-3 md:hidden">
      <Link to={overview} activeOptions={{ exact: true }} className={className}>
        Overview
      </Link>
      <Link to={library} className={className}>
        Library
      </Link>
    </nav>
  );
}
