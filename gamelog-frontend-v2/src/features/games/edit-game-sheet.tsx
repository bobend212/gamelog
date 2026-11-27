import { Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Sheet,
  SheetClose,
  SheetContent,
  SheetDescription,
  SheetFooter,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { GameCover } from "./game-cover";
import { GameEntryForm } from "./game-entry-form";
import type { Game } from "./types";
import { useGameEntry } from "./use-game-entry";

export function EditGameSheet({
  game,
  onClose,
  onRemove,
}: {
  game: Game | null;
  onClose: () => void;
  onRemove: (game: Game) => void;
}) {
  return (
    <Sheet open={game !== null} onOpenChange={(open) => !open && onClose()}>
      <SheetContent className="w-full gap-0 overflow-y-auto sm:max-w-[440px]">
        {game && <EditGamePanel key={game.id} initial={game} onRemove={onRemove} />}
      </SheetContent>
    </Sheet>
  );
}

function EditGamePanel({ initial, onRemove }: { initial: Game; onRemove: (game: Game) => void }) {
  const { game, change, saveState } = useGameEntry(initial);

  return (
    <>
      <SheetHeader className="flex-row items-center gap-3.5 border-b p-5 pr-12">
        <GameCover game={game} className="w-12 shrink-0 rounded-md" />
        <div className="flex min-w-0 flex-col gap-1">
          <SheetTitle className="text-lg leading-snug">{game.title}</SheetTitle>
          <SheetDescription aria-live="polite">{saveState}</SheetDescription>
        </div>
      </SheetHeader>
      <div className="p-5">
        <GameEntryForm game={game} onChange={change} />
      </div>
      <SheetFooter className="flex-row items-center justify-between border-t p-4">
        <Button
          variant="ghost"
          size="lg"
          className="text-destructive"
          onClick={() => onRemove(game)}
        >
          <Trash2 aria-hidden />
          Remove
        </Button>
        <SheetClose asChild>
          <Button size="lg" className="px-5">
            Done
          </Button>
        </SheetClose>
      </SheetFooter>
    </>
  );
}
