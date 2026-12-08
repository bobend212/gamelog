import { Play } from "lucide-react";
import { useId } from "react";
import { Dialog, DialogTrigger } from "@/components/ui/dialog";
import { VideoDialogContent } from "./trailer-button";

type Video = { key: string; name: string | null };

export function VideoGallery({ videos, title }: { videos: Video[]; title: string }) {
  const headingId = useId();

  if (videos.length === 0) return null;

  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-3">
      <h2 id={headingId} className="text-xl font-semibold tracking-tight">
        Videos
      </h2>
      <ul className="flex snap-x snap-mandatory gap-3 overflow-x-auto pb-2">
        {videos.map((video) => {
          const name = video.name ?? "Video";
          return (
            <li key={video.key} className="w-64 shrink-0 snap-start md:w-72">
              <Dialog>
                <DialogTrigger asChild>
                  <button
                    type="button"
                    aria-label={`Play ${name}`}
                    className="group flex w-full cursor-pointer flex-col gap-2 rounded-xl text-left outline-ring focus-visible:outline-2"
                  >
                    <span className="relative block overflow-hidden rounded-xl bg-muted">
                      <img
                        src={`https://i.ytimg.com/vi/${video.key}/mqdefault.jpg`}
                        alt=""
                        loading="lazy"
                        className="aspect-video w-full object-cover transition-transform duration-300 group-hover:scale-105"
                      />
                      <span className="absolute inset-0 grid place-items-center">
                        <span className="grid size-12 place-items-center rounded-full bg-background/75 text-foreground backdrop-blur-sm transition-colors group-hover:bg-primary group-hover:text-primary-foreground">
                          <Play className="ml-0.5 size-5 fill-current" aria-hidden />
                        </span>
                      </span>
                    </span>
                    <span className="line-clamp-2 px-0.5 text-sm font-medium">{name}</span>
                  </button>
                </DialogTrigger>
                <VideoDialogContent
                  videoKey={video.key}
                  title={`${title} · ${name}`}
                  playerTitle={`${title}: ${name}`}
                />
              </Dialog>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
