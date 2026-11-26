import type { ReactNode } from "react";

export function Page({ children }: { children: ReactNode }) {
  return (
    <div className="mx-auto flex max-w-[1320px] flex-col gap-8 px-4 py-5 md:px-10 md:py-8">
      {children}
    </div>
  );
}

export function PageHeader({
  eyebrow,
  title,
  actions,
}: {
  eyebrow?: string;
  title: string;
  actions?: ReactNode;
}) {
  return (
    <header className="flex flex-wrap items-end justify-between gap-4">
      <div>
        {eyebrow && (
          <p className="mb-1.5 text-[13px] font-medium text-muted-foreground">{eyebrow}</p>
        )}
        <h1 className="font-heading text-3xl font-semibold tracking-tight md:text-[34px]">
          {title}
        </h1>
      </div>
      {actions && <div className="flex flex-wrap gap-2.5">{actions}</div>}
    </header>
  );
}

export function NotMigrated({ title }: { title: string }) {
  return (
    <Page>
      <PageHeader title={title} />
      <p className="max-w-prose rounded-2xl border border-dashed p-6 text-sm text-muted-foreground">
        This section has not moved to the new app yet. It is still available in the classic app.
      </p>
    </Page>
  );
}
