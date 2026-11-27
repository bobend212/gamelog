import { useCallback, useEffect, useRef, useState } from "react";
import { useUpdateGame } from "./mutations";
import type { Game, GameUpdate } from "./types";

export function useGameEntry(initial: Game) {
  const [game, setGame] = useState(initial);
  const update = useUpdateGame();

  const change = (patch: GameUpdate) => {
    const previous = game;
    setGame((current) => ({ ...current, ...patch }));
    update.mutate(
      { id: initial.id, patch },
      { onSuccess: setGame, onError: () => setGame(previous) },
    );
  };

  const saveState =
    update.status === "pending"
      ? "Saving..."
      : update.status === "success"
        ? "Saved"
        : update.status === "error"
          ? "Not saved"
          : "Changes save as you go";

  return { game, change, saveState };
}

export function useAutosave<T>(serverValue: T, save: (value: T) => void, delay = 700) {
  const [value, setValue] = useState(serverValue);
  const pending = useRef<{ value: T } | null>(null);
  const timer = useRef<ReturnType<typeof setTimeout>>(undefined);
  const saveRef = useRef(save);
  saveRef.current = save;

  const flush = useCallback(() => {
    clearTimeout(timer.current);
    if (pending.current) {
      const next = pending.current.value;
      pending.current = null;
      saveRef.current(next);
    }
  }, []);

  useEffect(() => flush, [flush]);

  const change = (next: T) => {
    setValue(next);
    clearTimeout(timer.current);
    pending.current = Object.is(next, serverValue) ? null : { value: next };
    if (pending.current) {
      timer.current = setTimeout(flush, delay);
    }
  };

  return { value, change, flush };
}
