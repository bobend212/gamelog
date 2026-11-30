import { Search } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { Input } from "@/components/ui/input";

export function SearchBox({
  value,
  onChange,
  label = "Search your library",
}: {
  value: string;
  onChange: (q: string) => void;
  label?: string;
}) {
  const [text, setText] = useState(value);
  const onChangeRef = useRef(onChange);
  onChangeRef.current = onChange;

  useEffect(() => setText(value), [value]);

  useEffect(() => {
    if (text === value) return;
    const timer = setTimeout(() => onChangeRef.current(text), 300);
    return () => clearTimeout(timer);
  }, [text, value]);

  return (
    <label className="relative flex-1 basis-60">
      <span className="sr-only">{label}</span>
      <Search
        className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
        aria-hidden
      />
      <Input
        type="search"
        placeholder={label}
        className="h-10 pl-9"
        value={text}
        onChange={(e) => setText(e.target.value)}
      />
    </label>
  );
}
