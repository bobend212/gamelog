import { ChevronLeft, ChevronRight } from "lucide-react";
import { useId, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTitle } from "@/components/ui/dialog";
import { tmdbImage } from "@/lib/tmdb";

type ImageSize = "thumbnail" | "full";

const tmdbBackdrop = (path: string, size: ImageSize) =>
  tmdbImage(path, size === "thumbnail" ? "w780" : "w1280");

export function BackdropGallery({
  backdrops,
  title,
  imageUrl = tmdbBackdrop,
}: {
  backdrops: string[];
  title: string;
  imageUrl?: (path: string, size: ImageSize) => string;
}) {
  const headingId = useId();
  const [open, setOpen] = useState(false);
  const [index, setIndex] = useState(0);

  if (backdrops.length === 0) return null;

  const count = backdrops.length;
  const current = backdrops[index];
  const step = (by: number) => setIndex((i) => (i + by + count) % count);
  const show = (i: number) => {
    setIndex(i);
    setOpen(true);
  };

  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-3">
      <h2 id={headingId} className="text-xl font-semibold tracking-tight">
        Images
      </h2>
      <ul className="flex snap-x snap-mandatory gap-3 overflow-x-auto pb-2">
        {backdrops.map((path, i) => (
          <li key={path} className="shrink-0 snap-start">
            <button
              type="button"
              onClick={() => show(i)}
              aria-label={`Open image ${i + 1} of ${count}`}
              className="block cursor-pointer overflow-hidden rounded-xl outline-ring focus-visible:outline-2"
            >
              <img
                src={imageUrl(path, "thumbnail")}
                alt=""
                loading="lazy"
                className="aspect-video w-64 bg-muted object-cover md:w-80"
              />
            </button>
          </li>
        ))}
      </ul>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent
          className="gap-3 sm:max-w-5xl"
          aria-describedby={undefined}
          onKeyDown={(event) => {
            if (event.key === "ArrowLeft") step(-1);
            if (event.key === "ArrowRight") step(1);
          }}
        >
          <DialogTitle className="pr-8 leading-snug">
            {title} · Image {index + 1} of {count}
          </DialogTitle>
          {current && (
            <img
              src={imageUrl(current, "full")}
              alt={`${title}, still ${index + 1}`}
              className="aspect-video w-full rounded-lg bg-muted object-cover"
            />
          )}
          {count > 1 && (
            <div className="flex justify-between gap-2">
              <Button variant="outline" size="lg" onClick={() => step(-1)}>
                <ChevronLeft aria-hidden />
                Previous
              </Button>
              <Button variant="outline" size="lg" onClick={() => step(1)}>
                Next
                <ChevronRight aria-hidden />
              </Button>
            </div>
          )}
        </DialogContent>
      </Dialog>
    </section>
  );
}
