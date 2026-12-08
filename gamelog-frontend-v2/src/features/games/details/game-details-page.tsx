import { useQuery } from "@tanstack/react-query";
import { Link, useNavigate } from "@tanstack/react-router";
import { ChevronLeft, ExternalLink, Heart, Trash2 } from "lucide-react";
import { useId, useState } from "react";
import { BackdropGallery } from "@/components/backdrop-gallery";
import { Page } from "@/components/layout/page";
import { LoadError } from "@/components/load-error";
import { TrailerButton } from "@/components/trailer-button";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { VideoGallery } from "@/components/video-gallery";
import { formatDate, igdbScreenshot } from "@/lib/format";
import { GameCover } from "../game-cover";
import { GameEntryForm } from "../game-entry-form";
import { useRemoveGame } from "../mutations";
import { gameDetailsQuery } from "../queries";
import { StatusBadge } from "../status-badge";
import type { Game, GameDetails } from "../types";
import { useGameEntry } from "../use-game-entry";

type ExternalDetails = NonNullable<GameDetails["details"]>;
type TimeToBeat = NonNullable<ExternalDetails["timeToBeat"]>;

export function GameDetailsPage({ id }: { id: number }) {
  const { data, isPending, isError, refetch } = useQuery(gameDetailsQuery(id));

  return (
    <Page>
      <Link
        to="/games/library"
        className="-mb-4 inline-flex min-h-9 items-center gap-1 self-start text-sm font-medium text-muted-foreground hover:text-foreground"
      >
        <ChevronLeft className="size-4" aria-hidden />
        Library
      </Link>
      {isPending ? (
        <DetailsSkeleton />
      ) : isError ? (
        <LoadError onRetry={() => refetch()} />
      ) : (
        <GameDetailsContent game={data.game} details={data.details} />
      )}
    </Page>
  );
}

function GameDetailsContent({ game, details }: { game: Game; details: ExternalDetails | null }) {
  const platforms = details?.releaseDates.map((r) => r.platform) ?? [];

  return (
    <>
      <div className="flex flex-col">
        <div className="h-44 overflow-hidden rounded-2xl bg-muted md:h-72">
          {details?.additionalImageUrl && (
            <img
              src={details.additionalImageUrl}
              alt=""
              className="size-full object-cover object-[center_25%]"
            />
          )}
        </div>
        <div className="flex flex-wrap items-end gap-5 px-2 md:gap-6">
          <GameCover
            game={game}
            className="-mt-16 w-28 shrink-0 rounded-xl border-4 border-background shadow-2xl md:-mt-24 md:w-44"
          />
          <div className="flex min-w-0 flex-1 basis-72 flex-col gap-2.5 pt-3">
            <div className="flex flex-wrap items-center gap-2.5">
              <StatusBadge status={game.status} />
              {game.favorite && (
                <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-status-wishlist">
                  <Heart className="size-3.5 fill-status-wishlist" aria-hidden />
                  Favorite
                </span>
              )}
            </div>
            <h1 className="text-3xl font-semibold tracking-tight md:text-4xl">{game.title}</h1>
            <p className="text-sm text-muted-foreground">
              {[
                game.releaseDate ? `Released ${formatDate(game.releaseDate)}` : "Release date TBA",
                platforms.join(", "),
              ]
                .filter(Boolean)
                .join(" · ")}
            </p>
            {details && details.genres.length > 0 && (
              <ul aria-label="Genres" className="flex flex-wrap gap-1.5">
                {details.genres.map((genre) => (
                  <li
                    key={genre}
                    className="rounded-full border px-2.5 py-0.5 text-xs font-medium text-muted-foreground"
                  >
                    {genre}
                  </li>
                ))}
              </ul>
            )}
            {(details?.trailerKey || details?.igdbUrl) && (
              <div className="flex flex-wrap gap-2 pt-1">
                {details.trailerKey && (
                  <TrailerButton videoKey={details.trailerKey} title={game.title} />
                )}
                {details.igdbUrl && (
                  <Button variant="outline" size="lg" asChild>
                    <a href={details.igdbUrl} target="_blank" rel="noreferrer">
                      View on IGDB
                      <ExternalLink aria-hidden />
                    </a>
                  </Button>
                )}
              </div>
            )}
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-start gap-8">
        <div className="flex min-w-0 flex-[2_1_480px] flex-col gap-8">
          {details ? (
            <IgdbDetails details={details} title={game.title} />
          ) : (
            <p className="rounded-2xl border border-dashed p-5 text-sm text-muted-foreground">
              IGDB has no extra details for this game.
            </p>
          )}
        </div>
        <EntryPanel key={game.id} initial={game} />
      </div>
    </>
  );
}

function IgdbDetails({ details, title }: { details: ExternalDetails; title: string }) {
  const [storyOpen, setStoryOpen] = useState(false);

  return (
    <>
      {details.summary && (
        <section className="flex flex-col gap-2.5">
          <h2 className="text-xl font-semibold tracking-tight">About</h2>
          <p className="max-w-prose leading-relaxed whitespace-pre-line text-foreground/85">
            {details.summary}
          </p>
        </section>
      )}
      {details.storyline && (
        <section className="flex flex-col gap-2.5">
          <h2 className="text-xl font-semibold tracking-tight">Storyline</h2>
          <p
            className={`max-w-prose leading-relaxed whitespace-pre-line text-foreground/85 ${storyOpen ? "" : "line-clamp-4"}`}
          >
            {details.storyline}
          </p>
          <button
            type="button"
            aria-expanded={storyOpen}
            onClick={() => setStoryOpen(!storyOpen)}
            className="cursor-pointer self-start text-sm font-medium text-primary hover:underline"
          >
            {storyOpen ? "Show less" : "Show more"}
          </button>
        </section>
      )}
      {details.timeToBeat && <TimeToBeatSection timeToBeat={details.timeToBeat} />}
      <GameFacts details={details} />
      <VideoGallery videos={details.videos} title={title} />
      <BackdropGallery backdrops={details.screenshots} title={title} imageUrl={igdbScreenshot} />
      {details.releaseDates.length > 0 && (
        <section className="flex flex-col gap-3">
          <h2 className="text-xl font-semibold tracking-tight">Release dates</h2>
          <div className="overflow-hidden rounded-2xl border">
            <table className="w-full text-left text-sm">
              <thead className="bg-card text-[11.5px] tracking-wide text-muted-foreground uppercase">
                <tr>
                  <th scope="col" className="px-4 py-2.5 font-semibold">
                    Platform
                  </th>
                  <th scope="col" className="px-4 py-2.5 font-semibold">
                    Date
                  </th>
                  <th scope="col" className="px-4 py-2.5 font-semibold">
                    Type
                  </th>
                </tr>
              </thead>
              <tbody>
                {details.releaseDates.flatMap((platform) =>
                  platform.releases.map((release) => (
                    <tr key={`${platform.platform}-${release.date}`} className="border-t">
                      <td className="px-4 py-3 font-medium">{platform.platform}</td>
                      <td className="px-4 py-3 text-muted-foreground">
                        {formatDate(release.date)}
                      </td>
                      <td className="px-4 py-3 text-muted-foreground">
                        {release.status ? releaseLabel(release.status) : "-"}
                      </td>
                    </tr>
                  )),
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </>
  );
}

const ttbColumns = ["", "grid-cols-1", "grid-cols-2", "grid-cols-3"];

function TimeToBeatSection({ timeToBeat }: { timeToBeat: TimeToBeat }) {
  const headingId = useId();
  const items = [
    { label: "Main story", hours: timeToBeat.mainStory },
    { label: "Main + extras", hours: timeToBeat.mainExtras },
    { label: "Completionist", hours: timeToBeat.completionist },
  ].filter((item) => item.hours != null);
  const reports = timeToBeat.submissions;

  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-3">
      <h2 id={headingId} className="text-xl font-semibold tracking-tight">
        Time to beat
      </h2>
      <dl
        className={`grid gap-px overflow-hidden rounded-2xl border bg-border ${ttbColumns[items.length]}`}
      >
        {items.map((item) => (
          <div key={item.label} className="flex min-w-0 flex-col gap-1 bg-card px-4 py-3.5">
            <dt className="text-[12.5px] text-muted-foreground">{item.label}</dt>
            <dd className="text-2xl font-semibold tracking-tight">{item.hours} h</dd>
          </div>
        ))}
      </dl>
      {reports > 0 && (
        <p className="text-xs text-muted-foreground">
          Average of {reports} player {reports === 1 ? "report" : "reports"} on IGDB.
        </p>
      )}
    </section>
  );
}

function GameFacts({ details }: { details: ExternalDetails }) {
  const headingId = useId();
  const facts = [
    { label: ["Developer", "Developers"], values: details.developers },
    { label: ["Publisher", "Publishers"], values: details.publishers },
    { label: ["Game mode", "Game modes"], values: details.gameModes },
    { label: ["Perspective", "Perspectives"], values: details.perspectives },
    { label: ["Theme", "Themes"], values: details.themes },
  ].filter((fact) => fact.values.length > 0);

  if (facts.length === 0) return null;

  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-3">
      <h2 id={headingId} className="text-xl font-semibold tracking-tight">
        Details
      </h2>
      <dl className="grid grid-cols-1 gap-x-6 gap-y-4 rounded-2xl border bg-card p-5 sm:grid-cols-2">
        {facts.map(({ label, values }) => (
          <div key={label[0]} className="flex min-w-0 flex-col gap-1">
            <dt className="text-[12.5px] text-muted-foreground">
              {values.length === 1 ? label[0] : label[1]}
            </dt>
            <dd className="text-sm leading-relaxed font-medium">{values.join(", ")}</dd>
          </div>
        ))}
      </dl>
    </section>
  );
}

function releaseLabel(status: string) {
  const text = status.replaceAll("_", " ").toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}

function EntryPanel({ initial }: { initial: Game }) {
  const { game, change, saveState } = useGameEntry(initial);
  const navigate = useNavigate();
  const removeGame = useRemoveGame();
  const titleId = useId();

  const remove = async () => {
    await navigate({ to: "/games/library" });
    removeGame(game);
  };

  return (
    <aside
      aria-labelledby={titleId}
      className="flex w-full min-w-0 flex-[1_1_340px] flex-col rounded-2xl border bg-card lg:max-w-[460px]"
    >
      <div className="flex items-center justify-between gap-3 border-b px-5 py-4">
        <h2 id={titleId} className="text-lg font-semibold tracking-tight">
          Your entry
        </h2>
        <p aria-live="polite" className="text-[13px] text-muted-foreground">
          {saveState}
        </p>
      </div>
      <div className="p-5">
        <GameEntryForm game={game} onChange={change} />
      </div>
      <div className="flex flex-wrap items-center justify-between gap-3 border-t px-5 py-3">
        <span className="text-[13px] text-muted-foreground">
          Added {formatDate(game.createdAt)}
        </span>
        <Button variant="ghost" size="lg" className="text-destructive" onClick={remove}>
          <Trash2 aria-hidden />
          Remove from library
        </Button>
      </div>
    </aside>
  );
}

function DetailsSkeleton() {
  return (
    <div className="flex flex-col gap-6">
      <Skeleton className="h-44 rounded-2xl md:h-72" />
      <Skeleton className="h-10 w-2/3" />
      <Skeleton className="h-40 rounded-2xl" />
    </div>
  );
}
