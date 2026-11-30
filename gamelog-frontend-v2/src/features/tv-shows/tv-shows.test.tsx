import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { Episode, TVShow } from "@/features/tv-shows/types";
import {
  anEpisode,
  appleTvAmazonChannel,
  aSeason,
  aTVPage,
  aTVShow,
  disneyPlus,
  primeVideo,
  type TVShowFixture,
  tvStats,
} from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

const ringsOfPower = aTVShow({
  id: 1836,
  name: "The Rings of Power",
  numberOfEpisodes: 24,
  numberOfSeasons: 3,
  totalWatchedEpisodes: 16,
  nextEpisode: "S03:E01",
  vodProviders: [primeVideo],
  seasons: [
    aSeason({ id: 11, seasonNumber: 1, watchedCount: 8, rating: 8 }),
    aSeason({ id: 12, seasonNumber: 2, watchedCount: 8, rating: 8 }),
    aSeason({ id: 13, seasonNumber: 3, airDate: null }),
  ],
});

const severance = aTVShow({ id: 1900, name: "Severance", trackingType: "WISHLIST" });
const tulsaKing = aTVShow({
  id: 1870,
  name: "Tulsa King",
  numberOfEpisodes: 10,
  numberOfSeasons: 1,
  totalWatchedEpisodes: 4,
  airedEpisodes: 6,
  nextEpisode: "S01:E05",
  nextEpisodeAired: true,
  seasons: [
    aSeason({ id: 21, seasonNumber: 1, episodeCount: 10, watchedCount: 4, airedEpisodeCount: 6 }),
  ],
});
const tulsaKingAirDates = [
  "2022-11-13",
  "2022-11-20",
  "2022-11-27",
  "2022-12-04",
  "2022-12-11",
  "2022-12-18",
  "2099-01-07",
  null,
  null,
  null,
];
const tulsaKingEpisodes: Episode[] = tulsaKingAirDates.map((airDate, i) =>
  anEpisode({
    episodeNumber: i + 1,
    name: `Episode ${i + 1}`,
    overview: i < 6 ? `Overview of episode ${i + 1}.` : "",
    airDate,
    runtime: i < 6 ? 45 : null,
    episodeType: i === 9 ? "finale" : "standard",
  }),
);
const theBear = aTVShow({
  id: 1950,
  name: "The Bear",
  vodProviders: [appleTvAmazonChannel, disneyPlus],
});

const providers = [
  { id: 2363, name: "Polsat Box Go", logoPath: "/polsat.png", count: 5 },
  { ...primeVideo, count: 1 },
  { ...disneyPlus, count: 1 },
  { ...appleTvAmazonChannel, count: 1 },
];

function mockTVShows(
  shows: TVShowFixture[],
  subscribed: number[] = [],
  episodes: Record<string, Episode[]> = {},
  details: Record<string, { overview?: string; trailerKey?: string; backdrops?: string[] }> = {},
) {
  let current = shows.map((show) => ({ ...show }));
  const listRequests: URLSearchParams[] = [];
  const providerRequests: (string | null)[] = [];
  const requests: string[] = [];
  const deletes: number[] = [];
  const episodeLanguages: (string | null)[] = [];

  const markAll = (show: TVShowFixture): TVShowFixture => ({
    ...show,
    seasons: show.seasons.map((s) => ({ ...s, watchedCount: s.episodeCount })),
  });

  server.use(
    http.get("*/api/tv-shows/stats", ({ request }) => {
      const params = new URL(request.url).searchParams;
      return HttpResponse.json(
        params.get("subscribed") === "true"
          ? { ...tvStats, total: 3, watching: 1, wishlist: 2 }
          : params.get("provider")
            ? { ...tvStats, total: 1, watching: 1 }
            : tvStats,
      );
    }),
    http.get("*/api/vod-providers", () =>
      HttpResponse.json(
        [primeVideo, disneyPlus, appleTvAmazonChannel].map((service) => ({
          ...service,
          subscribed: subscribed.includes(service.id),
        })),
      ),
    ),
    http.get("*/api/tv-shows", ({ request }) => {
      const params = new URL(request.url).searchParams;
      listRequests.push(params);
      const type = params.get("trackingType");
      const provider = Number(params.get("provider"));
      const mine = params.get("subscribed") === "true";
      return HttpResponse.json(
        aTVPage(
          current.filter(
            (s) =>
              (!type || s.trackingType === type) &&
              (!provider || s.vodProviders.some((p) => p.id === provider)) &&
              (!mine || s.vodProviders.some((p) => subscribed.includes(p.id))),
          ),
        ),
      );
    }),
    http.get("*/api/tv-shows/providers", ({ request }) => {
      providerRequests.push(new URL(request.url).searchParams.get("trackingType"));
      return HttpResponse.json(providers);
    }),
    http.get<{ id: string; season: string }>(
      "*/api/tv-shows/:id/seasons/:season/episodes",
      ({ params, request }) => {
        episodeLanguages.push(new URL(request.url).searchParams.get("language"));
        return HttpResponse.json(episodes[`${params.id}-${params.season}`] ?? []);
      },
    ),
    http.get<{ id: string }>("*/api/tv-shows/:id/details", ({ params, request }) => {
      const show = details[`${params.id}-${new URL(request.url).searchParams.get("language")}`];
      return HttpResponse.json({
        overview: show?.overview ?? null,
        trailerKey: show?.trailerKey ?? null,
        backdrops: show?.backdrops ?? [],
      });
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
  return { listRequests, providerRequests, requests, deletes, episodeLanguages };
}

describe("TV shows library", () => {
  it("opens on Watching and shows every status under All", async () => {
    const api = mockTVShows([ringsOfPower, severance]);
    const { router } = renderApp("/tv-shows/library");

    await screen.findByRole("link", { name: /The Rings of Power/ });
    expect(screen.queryByRole("link", { name: /Severance/ })).not.toBeInTheDocument();
    expect(api.listRequests.at(-1)?.get("trackingType")).toBe("WATCHING");
    const statuses = screen.getByRole("group", { name: "Filter by status" });
    expect(within(statuses).getByRole("button", { name: /^Watching/ })).toHaveAttribute(
      "aria-pressed",
      "true",
    );

    await userEvent.click(within(statuses).getByRole("button", { name: /^All/ }));

    expect(await screen.findByRole("link", { name: /Severance/ })).toBeInTheDocument();
    expect(api.listRequests.at(-1)?.get("trackingType")).toBeNull();
    expect(router.state.location.search).toEqual({ type: "ALL" });

    await userEvent.click(within(statuses).getByRole("button", { name: /^Watching/ }));

    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /Severance/ })).not.toBeInTheDocument(),
    );
    expect(router.state.location.search).toEqual({});
  });

  it("sorts the library and shows it as a table", async () => {
    const api = mockTVShows([ringsOfPower, severance]);
    const { router } = renderApp("/tv-shows/library?type=ALL");

    await screen.findByRole("link", { name: /The Rings of Power/ });
    expect(api.listRequests.at(-1)?.get("sortBy")).toBe("UPDATED_AT");
    expect(api.listRequests.at(-1)?.get("sortDirection")).toBe("DESC");
    expect(api.listRequests.at(-1)?.get("language")).toBe("PL");

    await userEvent.click(screen.getByRole("combobox", { name: "Sort by" }));
    await userEvent.click(await screen.findByRole("option", { name: "Title" }));

    await waitFor(() => expect(api.listRequests.at(-1)?.get("sortBy")).toBe("TITLE"));
    expect(api.listRequests.at(-1)?.get("sortDirection")).toBe("ASC");

    await userEvent.click(screen.getByRole("button", { name: "Sorted ascending" }));
    await waitFor(() => expect(api.listRequests.at(-1)?.get("sortDirection")).toBe("DESC"));

    await userEvent.click(screen.getByRole("button", { name: "List view" }));

    const table = await screen.findByRole("table");
    const rings = within(table).getByRole("row", { name: /The Rings of Power/ });
    expect(within(rings).getByText("Watching")).toBeInTheDocument();
    expect(within(rings).getByText("16/24")).toBeInTheDocument();
    expect(within(rings).getByText("Next S03E01 · date TBA")).toBeInTheDocument();
    expect(within(rings).getByText("On Amazon Prime Video")).toBeInTheDocument();
    const wishlist = within(table).getByRole("row", { name: /Severance/ });
    expect(within(wishlist).getByText("Wishlist")).toBeInTheDocument();
    expect(router.state.location.search).toEqual({
      type: "ALL",
      sort: "TITLE",
      dir: "DESC",
      view: "list",
    });
  });

  it("shows progress on cards and filters by status", async () => {
    const api = mockTVShows([ringsOfPower, severance]);
    const { router } = renderApp("/tv-shows/library");

    const card = await screen.findByRole("link", { name: /The Rings of Power/ });
    expect(within(card).getByText("Next S03E01 · date TBA")).toBeInTheDocument();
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
    expect(api.listRequests.at(-1)?.get("provider")).toBe("119");
    expect(api.listRequests.at(-1)?.get("trackingType")).toBe("WATCHING");
    expect(router.state.location.search).toEqual({
      type: "WATCHING",
      provider: 119,
    });
  });
  it("filters by my services within a status with status counts for them", async () => {
    const api = mockTVShows([ringsOfPower, severance, theBear], [disneyPlus.id]);
    const { router } = renderApp("/tv-shows/library?type=WATCHING");

    await screen.findByRole("link", { name: /The Rings of Power/ });
    const services = screen.getByRole("group", { name: "Where to watch" });
    const mine = await within(services).findByRole("button", { name: /^My services/ });
    await waitFor(() => expect(mine).toHaveTextContent("My services1"));
    await userEvent.click(mine);

    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /The Rings of Power/ })).not.toBeInTheDocument(),
    );
    expect(screen.getByRole("link", { name: /The Bear/ })).toBeInTheDocument();
    expect(screen.getByText("1 show on your services in Watching")).toBeInTheDocument();
    const statuses = screen.getByRole("group", { name: "Filter by status" });
    await waitFor(() =>
      expect(within(statuses).getByRole("button", { name: /^All/ })).toHaveTextContent("All3"),
    );
    expect(api.listRequests.at(-1)?.get("subscribed")).toBe("true");
    expect(api.listRequests.at(-1)?.get("trackingType")).toBe("WATCHING");
    expect(router.state.location.search).toEqual({ type: "WATCHING", provider: "mine" });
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
    await userEvent.click(
      screen.getByRole("button", { name: "Mark all aired episodes of Season 3 watched" }),
    );

    await waitFor(() =>
      expect(api.requests).toEqual(["watched 13 1", "rate 13 8", "watched 13 8"]),
    );
    expect(await screen.findByText("All watched")).toBeInTheDocument();
  });

  it("marks only aired episodes with All and says the next one has not aired", async () => {
    const api = mockTVShows([tulsaKing]);
    renderApp("/tv-shows/library/1870");

    expect(await screen.findByText("4 of 10 episodes · 6 aired")).toBeInTheDocument();
    expect(screen.getByText(/· 6 of 10 aired$/)).toBeInTheDocument();
    expect(screen.getByText("Next: S01E05")).toBeInTheDocument();

    const markAll = screen.getByRole("button", {
      name: "Mark all aired episodes of Season 1 watched",
    });
    await userEvent.click(markAll);

    expect(screen.getByText("Next: S01E07 (not aired yet)")).toBeInTheDocument();
    expect(markAll).toBeDisabled();
    await waitFor(() => expect(api.requests).toEqual(["watched 21 6"]));
  });

  it("lists the episodes of a season and marks them watched up to the ticked one", async () => {
    const api = mockTVShows([tulsaKing], [], { "1870-1": tulsaKingEpisodes });
    renderApp("/tv-shows/library/1870");

    expect(await screen.findByText("Next: S01E05 · Episode 5")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Episodes (10)" }));

    const list = await screen.findByRole("list", { name: "Season 1 episodes" });
    expect(within(list).getAllByRole("listitem")).toHaveLength(10);
    expect(within(list).getByText("Finale")).toBeInTheDocument();
    expect(within(list).getByText("Airs 7 Jan 2099")).toBeInTheDocument();
    expect(within(list).getByRole("button", { name: "E07 has not aired yet" })).toBeDisabled();

    await userEvent.click(within(list).getByRole("button", { name: "Mark watched up to E06" }));
    expect(screen.getByText("6 of 10 episodes · 6 aired")).toBeInTheDocument();

    await userEvent.click(
      within(list).getByRole("button", { name: "Unmark E03 and later episodes" }),
    );
    expect(screen.getByText("2 of 10 episodes · 6 aired")).toBeInTheDocument();
    expect(screen.getByText("Next: S01E03 · Episode 3")).toBeInTheDocument();
    await waitFor(() => expect(api.requests).toEqual(["watched 21 6", "watched 21 2"]));
  });

  it("shows the details of an episode and steps through the season", async () => {
    const api = mockTVShows([tulsaKing], [], { "1870-1": tulsaKingEpisodes });
    renderApp("/tv-shows/library/1870");

    await userEvent.click(await screen.findByRole("button", { name: "Episodes (10)" }));
    await userEvent.click(await screen.findByRole("button", { name: /Episode 5/ }));

    expect(screen.getByText("Overview of episode 5.")).toBeInTheDocument();
    expect(screen.getByText("Aired 11 Dec 2022 · 45 min · TMDB 7.5")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Mark watched" }));
    expect(screen.getByRole("button", { name: "Mark as unwatched" })).toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Next episode" }));
    await userEvent.click(screen.getByRole("button", { name: "Next episode" }));
    expect(screen.getByText("No description yet.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Not aired yet" })).toBeDisabled();

    await waitFor(() => expect(api.requests).toEqual(["watched 21 5"]));
  });

  it("shows the original name and English episodes in the original language", async () => {
    const show = { ...tulsaKing, name: "Król Tulsy", originalName: "Tulsa King" };
    const api = mockTVShows([show], [], { "1870-1": tulsaKingEpisodes });
    renderApp("/tv-shows/library/1870");

    expect(
      await screen.findByRole("heading", { name: "Król Tulsy", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText("Tulsa King")).toBeInTheDocument();
    await userEvent.click(
      within(screen.getByRole("complementary")).getByRole("button", { name: "Original" }),
    );

    expect(
      await screen.findByRole("heading", { name: "Tulsa King", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText("Król Tulsy")).toBeInTheDocument();
    await waitFor(() => expect(api.episodeLanguages).toEqual(["PL", "ORIGINAL"]));
  });

  it("shows the overview in the chosen language, the trailer and the images", async () => {
    const media = { trailerKey: "tulsa-trailer", backdrops: ["/tulsa.jpg", "/oklahoma.jpg"] };
    mockTVShows(
      [tulsaKing],
      [],
      {},
      {
        "1870-PL": { overview: "Mafioso z Nowego Jorku trafia do Tulsy.", ...media },
        "1870-ORIGINAL": { overview: "A New York mafia capo is sent to Tulsa.", ...media },
      },
    );
    renderApp("/tv-shows/library/1870");

    expect(await screen.findByText("Mafioso z Nowego Jorku trafia do Tulsy.")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Overview", level: 2 })).toBeInTheDocument();
    expect(
      within(screen.getByRole("region", { name: "Images" })).getAllByRole("listitem"),
    ).toHaveLength(2);
    await userEvent.click(screen.getByRole("button", { name: "Trailer" }));
    expect(await screen.findByTitle("Tulsa King trailer")).toHaveAttribute(
      "src",
      "https://www.youtube-nocookie.com/embed/tulsa-trailer?autoplay=1",
    );
    await userEvent.keyboard("{Escape}");
    await waitFor(() => expect(screen.queryByTitle("Tulsa King trailer")).not.toBeInTheDocument());
    await userEvent.click(
      within(screen.getByRole("complementary")).getByRole("button", { name: "Original" }),
    );

    expect(await screen.findByText("A New York mafia capo is sent to Tulsa.")).toBeInTheDocument();
    expect(screen.queryByText("Mafioso z Nowego Jorku trafia do Tulsy.")).not.toBeInTheDocument();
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
