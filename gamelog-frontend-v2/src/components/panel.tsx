import { type ReactNode, useId } from "react";

export function Panel({
  title,
  description,
  children,
}: {
  title: string;
  description: string;
  children: ReactNode;
}) {
  const titleId = useId();
  return (
    <section
      aria-labelledby={titleId}
      className="flex flex-col gap-1 rounded-2xl border bg-card p-5"
    >
      <h2 id={titleId} className="text-xl font-semibold tracking-tight">
        {title}
      </h2>
      <p className="mb-2 text-[13px] text-muted-foreground">{description}</p>
      {children}
    </section>
  );
}
