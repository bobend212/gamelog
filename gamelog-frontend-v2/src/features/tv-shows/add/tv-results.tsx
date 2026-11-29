import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import {
  AddButtons,
  AddedActions,
  OwnedActions,
  ResultRow,
  SearchResults,
} from "@/features/add/search-results";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { useAddTVShow, useUndoAddTVShow } from "../mutations";
import { tmdbTVSearchQuery } from "../queries";
import { trackingMeta } from "../tracking";
import { TrackingBadge, TVPoster } from "../tv-poster";
import type { TrackingType, TVShow } from "../types";

const addTypes: TrackingType[] = ["WISHLIST", "WATCHING", "COMPLETED"];

export function TVResults({ query, onClose }: { query: string; onClose: () => void }) {
  const language = useContentLanguage();
  const search = useQuery(tmdbTVSearchQuery(query));
  const [added, setAdded] = useState<Record<number, TVShow>>({});
  const add = useAddTVShow();
  const undo = useUndoAddTVShow();

  return (
    <SearchResults query={query} search={search} noun="TV shows">
      {(results) =>
        results.map((result) => {
          const addedShow = added[result.tmdbId];
          const owned = result.libraryTrackingType;
          const { title, subtitle } = localizedTitle(result.name, result.originalName, language);
          return (
            <ResultRow
              key={result.tmdbId}
              cover={
                <TVPoster
                  posterPath={result.posterPath}
                  size="w92"
                  className="w-11 shrink-0 rounded-md"
                />
              }
              title={title}
              subtitle={subtitle}
              year={result.firstAirDate}
            >
              {addedShow ? (
                <AddedActions
                  label={trackingMeta[addedShow.trackingType].label}
                  undoing={undo.isPending}
                  onUndo={() =>
                    undo.mutate(addedShow.id, {
                      onSuccess: () => setAdded(({ [result.tmdbId]: _removed, ...rest }) => rest),
                    })
                  }
                  open={
                    <Link
                      to="/tv-shows/library/$showId"
                      params={{ showId: addedShow.id }}
                      onClick={onClose}
                    >
                      Open
                    </Link>
                  }
                />
              ) : result.libraryId != null && owned != null ? (
                <OwnedActions
                  badge={
                    <TrackingBadge
                      label={trackingMeta[owned].label}
                      chip={trackingMeta[owned].chip}
                    />
                  }
                  open={
                    <Link
                      to="/tv-shows/library/$showId"
                      params={{ showId: result.libraryId }}
                      onClick={onClose}
                    >
                      Open
                    </Link>
                  }
                />
              ) : (
                <AddButtons
                  title={title}
                  disabled={add.isPending}
                  options={addTypes.map((type) => ({
                    value: type,
                    label: trackingMeta[type].label,
                  }))}
                  onAdd={(trackingType) =>
                    add.mutate(
                      { tmdbId: result.tmdbId, trackingType },
                      {
                        onSuccess: (show) =>
                          setAdded((prev) => ({ ...prev, [result.tmdbId]: show })),
                      },
                    )
                  }
                />
              )}
            </ResultRow>
          );
        })
      }
    </SearchResults>
  );
}
