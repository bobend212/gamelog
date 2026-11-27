import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { TVShow } from "@/features/tv-shows/types";
import { aSeason, aTVPage, aTVShow, type TVShowFixture, tvStats } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

const ringsOfPower = aTVShow({
  id: 1836,
  name: "The Rings of Power",
  numberOfEpisodes: 24,
  numberOfSeasons: 3,
  totalWatchedEpisodes: 16,
  nextEpisode: "S03:E01",
  vodProviders: ["/prime.png;Amazon Prime Video"],
  seasons: [
    aSeason({ id: 11, seasonNumber: 1, watchedCount: 8, rating: 8 }),
    aSeason({ id: 12, seasonNumber: 2, watchedCount: 8, rating: 8 }),
    aSeason({ id: 13, seasonNumber: 3, airDate: null }),
  ],
});

const severance = aTVShow({ id: 1900, name: "Severance", trackingType: "WISHLIST" });
const theBear = aTVShow({
  id: 1950,
  name: "The Bear",
  vodProviders: ["/apple-amazon.png;Apple TV Amazon Channel", "/disney.png;Disney Plus"],
});

const providers = [
  { name: "Polsat Box Go", logoPath: "/polsat.png", count: 5 },
  { name: "Amazon Prime Video", logoPath: "/prime.png", count: 1 },
  { name: "Disney Plus", logoPath: "/disney.png", count: 1 },
  { name: "Apple TV Amazon Channel", logoPath: "/apple-amazon.png", count: 1 },
];

function mockTVShows(shows: TVShowFixture[]) {
  let current = shows.map((show) => ({ ...show }));
  const listRequests: URLSearchParams[] = [];
  const providerRequests: (string | null)[] = [];
  const requests: string[] = [];
  const deletes: number[] = [];

  const markAll = (show: TVShowFixture): TVShowFixture => ({
    ...show,
    seasons: show.seasons.map((s) => ({ ...s, watchedCount: s.episodeCount })),
  });

  server.use(
    http.get("*/api/tv-shows/stats", ({ request }) =>
      HttpResponse.json(
        new URL(request.url).searchParams.get("provider")
          ? { ...tvStats, total: 1, watching: 1 }
          : tvStats,
      ),
    ),
    http.get("*/api/tv-shows", ({ request }) => {
      const params = new URL(request.url).searchParams;
      listRequests.push(params);
      const type = params.get("trackingType");
      const provider = params.get("provider") ?? "";
      return HttpResponse.json(
        aTVPage(
          current.filter(
            (s) =>
              (!type || s.trackingType === type) &&
              (!provider || s.vodProviders.some((p) => p.endsWith(`;${provider}`))),
          ),
        ),
      );
    }),
    http.get("*/api/tv-shows/providers", ({ request }) => {
      providerRequests.push(new URL(request.url).searchParams.get("trackingType"));
      return HttpResponse.json(providers);
    }),
    http.get<{ id: string }>("*/api/tv-shows/:id", ({ params }) =>
      HttpResponse.json(current.find((s) => s.id === Number(params.id))),
    ),
    http.patch<{ id: string }>("*/api/tv-shows/season/:id/watched", ({ params, request }) => {
      const count = Number(new URL(request.url).searchParams.get("count"));
      requests.push(`watched ${params.id} ${count}`);
      current = current.map((show) => ({
        ...show,
        seasons: show.seasons.map((s) =>
          s.id === Number(params.id) ? { ...s, watchedCount: count } : s,
        ),
      }));
      return new HttpResponse(null, { status: 200 });
    }),
    http.patch<{ id: string }>("*/api/tv-shows/season/:id/rate", ({ params, request }) => {
      requests.push(`rate ${params.id} ${new URL(request.url).searchParams.get("rating")}`);
      return new HttpResponse(null, { status: 200 });
    }),
    http.patch<{ id: string }>("*/api/tv-shows/:id", ({ params, request }) => {
      const type = new URL(request.url).searchParams.get("trackingType") as TVShow["trackingType"];
      requests.push(`tracking ${params.id} ${type}`);
      current = current.map((show) =>
        show.id === Number(params.id)
          ? type === "COMPLETED"
            ? markAll({ ...show, trackingType: type })
            : { ...show, trackingType: type }
          : show,
      );
      return new HttpResponse(null, { status: 200 });
    }),
    http.delete<{ id: string }>("*/api/tv-shows/:id", ({ params }) => {
      deletes.push(Number(params.id));
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return { listRequests, providerRequests, requests, deletes };
}

describe("TV shows library", () => {
  it("shows progress on cards and filters by status", async () => {
    const api = mockTVShows([ringsOfPower, severance]);
    const { router } = renderApp("/tv-shows/library");

    const card = await screen.findByRole("link", { name: /The Rings of Power/ });
    expect(within(card).getByText("Next S03E01")).toBeInTheDocument();
    expect(within(card).getByText("16/24")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /^Watching/ })).toHaveTextContent("Watching28");

    await userEvent.click(screen.getByRole("button", { name: /^Wishlist/ }));

    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /The Rings of Power/ })).not.toBeInTheDocument(),
    );
    expect(screen.getByRole("link", { name: /Severance/ })).toBeInTheDocument();
    expect(api.listRequests.at(-1)?.get("trackingType")).toBe("WISHLIST");
    expect(router.state.location.pathname).toBe("/tv-shows/library");
  });

  it("shows where to watch on cards and filters by streaming service within a status", async () => {
    const api = mockTVShows([ringsOfPower, severance, theBear]);
    const { router } = renderApp("/tv-shows/library?type=WATCHING");

    const card = await screen.findByRole("link", { name: /The Bear/ });
    expect(within(card).getByText("On Disney Plus, Apple TV Amazon Channel")).toBeInTheDocument();

    const services = screen.getByRole("group", { name: "Where to watch" });
    await waitFor(() =>
      expect(
        within(services)
          .getAllByRole("button")
          .map((b) => b.textContent),
      ).toEqual(["All", "Disney+1", "Prime Video1"]),
    );
    expect(screen.getByRole("combobox", { name: "More services" })).toBeInTheDocument();
    expect(api.providerRequests).toContain("WATCHING");

    expect(screen.getByRole("button", { name: /^Watching/ })).toHaveTextContent("Watching28");
    await userEvent.click(within(services).getByRole("button", { name: /^Prime Video/ }));

    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /The Bear/ })).not.toBeInTheDocument(),
    );
    expect(screen.getByRole("link", { name: /The Rings of Power/ })).toBeInTheDocument();
    expect(screen.getByText("1 show on Amazon Prime Video in Watching")).toBeInTheDocument();
    await waitFor(() =>
      expect(screen.getByRole("button", { name: /^Watching/ })).toHaveTextContent("Watching1"),
    );
    const statuses = screen.getByRole("group", { name: "Filter by status" });
    expect(within(statuses).getByRole("button", { name: /^All/ })).toHaveTextContent("All1");
    expect(api.listRequests.at(-1)?.get("provider")).toBe("Amazon Prime Video");
    expect(api.listRequests.at(-1)?.get("trackingType")).toBe("WATCHING");
    expect(router.state.location.search).toEqual({
      type: "WATCHING",
      provider: "Amazon Prime Video",
    });
  });
});

describe("TV show page", () => {
  it("tracks episodes and rates a season", async () => {
    const api = mockTVShows([ringsOfPower]);
    renderApp("/tv-shows/library/1836");

    expect(
      await screen.findByRole("heading", { name: "The Rings of Power", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText("16 of 24 episodes")).toBeInTheDocument();
    expect(screen.getByText("Next: S03E01")).toBeInTheDocument();
    expect(screen.getByRole("img", { name: "Amazon Prime Video" })).toBeInTheDocument();

    await userEvent.click(
      screen.getByRole("button", { name: "Mark next episode of Season 3 watched" }),
    );
    expect(screen.getByText("17 of 24 episodes")).toBeInTheDocument();
    expect(screen.getByText("Next: S03E02")).toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Rate Season 3 8 of 10" }));
    await userEvent.click(screen.getByRole("button", { name: "Mark all of Season 3 watched" }));

    await waitFor(() =>
      expect(api.requests).toEqual(["watched 13 1", "rate 13 8", "watched 13 8"]),
    );
    expect(await screen.findByText("All watched")).toBeInTheDocument();
  });

  it("marks every episode watched when the status changes to Completed", async () => {
    const api = mockTVShows([ringsOfPower]);
    renderApp("/tv-shows/library/1836");

    await userEvent.click(await screen.findByRole("button", { name: "Completed" }));

    await waitFor(() => expect(api.requests).toEqual(["tracking 1836 COMPLETED"]));
    expect(await screen.findByText("24 of 24 episodes")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Completed" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
  });

  it("explains that wishlist shows have no seasons yet", async () => {
    mockTVShows([severance]);
    renderApp("/tv-shows/library/1900");

    expect(
      await screen.findByText(
        "Seasons appear once you start watching. Set the status to Watching to track episodes.",
      ),
    ).toBeInTheDocument();
  });

  it("removes a show with undo and does not delete it", async () => {
    const api = mockTVShows([ringsOfPower]);
    const { router } = renderApp("/tv-shows/library/1836");

    await userEvent.click(await screen.findByRole("button", { name: "Remove from library" }));

    expect(await screen.findByText("The Rings of Power removed")).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/tv-shows/library");
    await userEvent.click(screen.getByRole("button", { name: "Undo" }));

    expect(await screen.findByRole("link", { name: /The Rings of Power/ })).toBeInTheDocument();
    expect(api.deletes).toEqual([]);
  });
});
