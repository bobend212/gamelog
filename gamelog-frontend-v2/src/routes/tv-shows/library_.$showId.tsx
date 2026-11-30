import { createFileRoute, notFound } from "@tanstack/react-router";
import { TVShowPage } from "@/features/tv-shows/tv-show-page";

export const Route = createFileRoute("/tv-shows/library_/$showId")({
  params: {
    parse: ({ showId }) => {
      const id = Number(showId);
      if (!Number.isInteger(id)) throw notFound();
      return { showId: id };
    },
    stringify: ({ showId }) => ({ showId: String(showId) }),
  },
  component: TVShowRoute,
});

function TVShowRoute() {
  const { showId } = Route.useParams();
  return <TVShowPage id={showId} />;
}
