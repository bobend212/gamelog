import { Gamepad2, Plus, Tv } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useOpenAdd } from "@/features/add/add-dialog";

const libraries = {
  games: {
    icon: Gamepad2,
    title: "Start your game library",
    text: "Add the games you are playing, have finished or want to play. Search covers every game on IGDB.",
    action: "Add your first game",
  },
  tv: {
    icon: Tv,
    title: "Start tracking TV shows",
    text: "Add the shows you are watching or want to watch, then tick off episodes season by season.",
    action: "Add your first show",
  },
};

export function EmptyLibrary({ library }: { library: keyof typeof libraries }) {
  const openAdd = useOpenAdd();
  const { icon: Icon, title, text, action } = libraries[library];

  return (
    <section className="flex flex-col items-center gap-5 rounded-2xl border bg-card px-6 py-14 text-center md:py-20">
      <span className="grid size-16 place-items-center rounded-2xl bg-primary/15 text-primary">
        <Icon className="size-8" aria-hidden />
      </span>
      <div className="flex max-w-md flex-col gap-2">
        <h2 className="text-2xl font-semibold tracking-tight">{title}</h2>
        <p className="leading-relaxed text-muted-foreground">{text}</p>
      </div>
      <Button size="lg" className="px-5" onClick={() => openAdd(library)}>
        <Plus aria-hidden />
        {action}
      </Button>
    </section>
  );
}
