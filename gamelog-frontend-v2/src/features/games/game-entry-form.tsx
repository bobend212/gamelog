import { cn } from "cn";
import { Heart } from "lucide-react";
import { useId } from "react";
import { RatingInput } from "@/components/rating-input";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { Textarea } from "@/components/ui/textarea";
import { todayIso } from "@/lib/format";
import { gameStatuses } from "./status";
import type { Game, GameStatus, GameUpdate } from "./types";
import { useAutosave } from "./use-game-entry";

const platforms = ["PS5", "PS4", "Xbox Series X/S", "Xbox One", "Switch", "PC", "Mobile"];

const labelClass = "text-[13px] font-semibold text-muted-foreground";

export function GameEntryForm({
  game,
  onChange,
}: {
  game: Game;
  onChange: (patch: GameUpdate) => void;
}) {
  const statusId = useId();
  const ratingId = useId();
  const platformId = useId();

  const changeStatus = (status: GameStatus) => {
    if (status === game.status) return;
    onChange(
      status === "COMPLETED" && !game.completedAt
        ? { status, completedAt: todayIso() }
        : { status },
    );
  };

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-2.5">
        <span id={statusId} className={labelClass}>
          Status
        </span>
        <fieldset aria-labelledby={statusId} className="min-w-0 grid grid-cols-3 gap-2">
          {gameStatuses.map((s) => {
            const active = game.status === s.status;
            return (
              <button
                key={s.status}
                type="button"
                aria-pressed={active}
                onClick={() => changeStatus(s.status)}
                className={cn(
                  "flex min-h-10 cursor-pointer items-center justify-center gap-1.5 rounded-lg border px-2 text-[13px] font-semibold outline-ring transition-colors focus-visible:outline-2",
                  active ? s.chip : "text-muted-foreground hover:border-muted-foreground/50",
                )}
              >
                <span className={cn("size-1.5 rounded-full", s.dot)} aria-hidden />
                {s.label}
              </button>
            );
          })}
        </fieldset>
      </div>

      <div className="flex flex-col gap-1.5">
        <div className="flex items-baseline justify-between">
          <span id={ratingId} className={labelClass}>
            Rating
          </span>
          <span className="flex items-center gap-2.5 text-[13px] text-muted-foreground">
            {game.rating != null ? `${game.rating.toFixed(1)} of 5` : "Not rated"}
            {game.rating != null && (
              <button
                type="button"
                onClick={() => onChange({ rating: null })}
                className="cursor-pointer font-medium text-primary hover:underline"
              >
                Clear
              </button>
            )}
          </span>
        </div>
        <RatingInput
          value={game.rating}
          onChange={(rating) => onChange({ rating })}
          labelledBy={ratingId}
        />
      </div>

      <label className="flex min-h-12 cursor-pointer items-center justify-between rounded-xl border px-3.5 text-sm font-medium">
        <span className="flex items-center gap-2.5">
          <Heart
            className={cn(
              "size-[18px]",
              game.favorite && "fill-status-wishlist text-status-wishlist",
            )}
            aria-hidden
          />
          Favorite
        </span>
        <Switch checked={game.favorite} onCheckedChange={(favorite) => onChange({ favorite })} />
      </label>

      <div className="flex flex-col gap-2.5">
        <span id={platformId} className={labelClass}>
          Platform
        </span>
        <fieldset aria-labelledby={platformId} className="min-w-0 flex flex-wrap gap-2">
          {platforms.map((platform) => {
            const active = game.platform === platform;
            return (
              <button
                key={platform}
                type="button"
                aria-pressed={active}
                onClick={() => onChange({ platform: active ? null : platform })}
                className={cn(
                  "min-h-9 cursor-pointer rounded-full border px-3 text-[13px] font-semibold outline-ring transition-colors focus-visible:outline-2",
                  active
                    ? "border-primary bg-primary/15 text-primary"
                    : "text-muted-foreground hover:border-muted-foreground/50",
                )}
              >
                {platform}
              </button>
            );
          })}
        </fieldset>
      </div>

      <div className="grid grid-cols-2 gap-3">
        <PlayTimeField playTime={game.playTime} onSave={(playTime) => onChange({ playTime })} />
        {game.status === "COMPLETED" && (
          <label className={cn("flex flex-col gap-2", labelClass)}>
            Completed on
            <Input
              type="date"
              className="h-10 text-foreground"
              value={game.completedAt ?? ""}
              onChange={(e) => onChange({ completedAt: e.target.value || null })}
            />
          </label>
        )}
      </div>

      <NotesField notes={game.notes} onSave={(notes) => onChange({ notes })} />
    </div>
  );
}

function PlayTimeField({
  playTime,
  onSave,
}: {
  playTime: number | null;
  onSave: (playTime: number | null) => void;
}) {
  const field = useAutosave(playTime == null ? "" : String(playTime), (value) =>
    onSave(value === "" ? null : Math.max(0, Number.parseInt(value, 10) || 0)),
  );

  return (
    <label className={cn("flex flex-col gap-2", labelClass)}>
      Play time (hours)
      <Input
        type="number"
        min={0}
        inputMode="numeric"
        placeholder="0"
        className="h-10 text-foreground"
        value={field.value}
        onChange={(e) => field.change(e.target.value)}
        onBlur={field.flush}
      />
    </label>
  );
}

function NotesField({
  notes,
  onSave,
}: {
  notes: string | null;
  onSave: (notes: string | null) => void;
}) {
  const field = useAutosave(notes ?? "", (value) => onSave(value.trim() === "" ? null : value));

  return (
    <label className={cn("flex flex-col gap-2", labelClass)}>
      Notes
      <Textarea
        rows={4}
        placeholder="What did you think?"
        className="min-h-26 text-foreground"
        value={field.value}
        onChange={(e) => field.change(e.target.value)}
        onBlur={field.flush}
      />
    </label>
  );
}
