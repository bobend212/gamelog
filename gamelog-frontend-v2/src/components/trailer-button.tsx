import { Play } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTitle, DialogTrigger } from "@/components/ui/dialog";

export function TrailerButton({ videoKey, title }: { videoKey: string; title: string }) {
  return (
    <Dialog>
      <DialogTrigger asChild>
        <Button variant="outline" size="lg">
          <Play aria-hidden />
          Trailer
        </Button>
      </DialogTrigger>
      <VideoDialogContent videoKey={videoKey} title={title} playerTitle={`${title} trailer`} />
    </Dialog>
  );
}

export function VideoDialogContent({
  videoKey,
  title,
  playerTitle,
}: {
  videoKey: string;
  title: string;
  playerTitle: string;
}) {
  return (
    <DialogContent
      className="gap-3 sm:max-w-4xl"
      aria-describedby={undefined}
      onOpenAutoFocus={(event) => {
        event.preventDefault();
        (event.currentTarget as HTMLElement).focus();
      }}
    >
      <DialogTitle className="pr-8 leading-snug">{title}</DialogTitle>
      <iframe
        src={`https://www.youtube-nocookie.com/embed/${videoKey}?autoplay=1`}
        title={playerTitle}
        allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
        allowFullScreen
        className="aspect-video w-full rounded-lg"
      />
    </DialogContent>
  );
}
