import { useSyncExternalStore } from "react";

export type ContentLanguage = "PL" | "ORIGINAL";

const STORAGE_KEY = "content-language";
const listeners = new Set<() => void>();

function readContentLanguage(): ContentLanguage {
  try {
    return localStorage.getItem(STORAGE_KEY) === "ORIGINAL" ? "ORIGINAL" : "PL";
  } catch {
    return "PL";
  }
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

export function useContentLanguage() {
  return useSyncExternalStore(subscribe, readContentLanguage);
}

export function setContentLanguage(language: ContentLanguage) {
  try {
    localStorage.setItem(STORAGE_KEY, language);
  } catch {
    return;
  }
  for (const listener of listeners) listener();
}

export function localizedTitle(polish: string, original: string | null, language: ContentLanguage) {
  const title = language === "ORIGINAL" && original ? original : polish;
  const other = language === "ORIGINAL" ? polish : original;
  return { title, subtitle: other && other !== title ? other : null };
}
