import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import {
  AddedActions,
  OwnedActions,
  ResultRow,
  SearchResults,
} from "@/features/add/search-results";
import { localizedTitle, useContentLanguage } from "@/lib/content-language";
import { MoviePoster } from "../movie-poster";
import { useAddMovie, useUndoAddMovie } from "../mutations";
import { tmdbMovieSearchQuery } from "../queries";

export function MovieResults({ query, onClose }: { query: string; onClose: () => void }) {
  const language = useContentLanguage();
  const search = useQuery(tmdbMovieSearchQuery(query));
  const [added, setAdded] = useState<Record<number, number>>({});
  const add = useAddMovie();
  const undo = useUndoAddMovie();

  return (
    <SearchResults query={query} search={search} noun="movies">
      {(results) =>
        results.map((result) => {
          const addedId = added[result.tmdbId];
          const ownedId = addedId ?? result.libraryId;
          const open =
            ownedId != null ? (
              <Link to="/movies/$movieId" params={{ movieId: ownedId }} onClick={onClose}>
                Open
              </Link>
            ) : null;
          const { title, subtitle } = localizedTitle(result.title, result.originalTitle, language);
          return (
            <ResultRow
              key={result.tmdbId}
              cover={
                <MoviePoster path={result.poster} size="w92" className="w-11 shrink-0 rounded-md" />
              }
              title={title}
              subtitle={subtitle}
              year={result.releaseDate}
            >
              {addedId != null ? (
                <AddedActions
                  label="Watchlist"
                  undoing={undo.isPending}
                  onUndo={() =>
                    undo.mutate(addedId, {
                      onSuccess: () => setAdded(({ [result.tmdbId]: _removed, ...rest }) => rest),
                    })
                  }
                  open={open}
                />
              ) : open ? (
                <OwnedActions
                  badge={
                    <span className="inline-flex items-center rounded-full border border-status-wishlist/60 bg-status-wishlist/15 px-2.5 py-0.5 text-xs font-semibold text-status-wishlist">
                      On watchlist
                    </span>
                  }
                  open={open}
                />
              ) : (
                <Button
                  size="lg"
                  className="ml-auto"
                  disabled={add.isPending}
                  onClick={() =>
                    add.mutate(result.tmdbId, {
                      onSuccess: (movie) =>
                        setAdded((prev) => ({ ...prev, [result.tmdbId]: movie.id })),
                    })
                  }
                >
                  Add to watchlist
                </Button>
              )}
            </ResultRow>
          );
        })
      }
    </SearchResults>
  );
}
