import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { components } from "@/api/schema";
import {
  aGame,
  aMovie,
  aMoviePage,
  aPage,
  aTVPage,
  aTVShow,
  dashboard,
  tvStats,
} from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

type SearchResult = components["schemas"]["GameSearchResponse"];
type TVSearchResult = components["schemas"]["TVShowSearchResponse"];
type MovieSearchResult = components["schemas"]["MovieSearchResponse"];

const results: SearchResult[] = [
  {
    externalId: 5001,
    title: "Hades II",
    imageUrl: null,
    releaseDate: "2025-09-25",
    libraryId: null,
    libraryStatus: null,
  },
  {
    externalId: 1113,
    title: "Hades",
    imageUrl: null,
    releaseDate: "2020-09-17",
    libraryId: 7,
    libraryStatus: "WISHLIST",
  },
];

function mockAddGame() {
  const searches: string[] = [];
  const posts: { externalId: number; status: string | null }[] = [];
  const deletes: number[] = [];

  server.use(
    http.get("*/api/games/dashboard", () => HttpResponse.json(dashboard)),
    http.get("*/api/games", () => HttpResponse.json(aPage([]))),
    http.get("*/api/games/search", ({ request }) => {
      searches.push(new URL(request.url).searchParams.get("query") ?? "");
      return HttpResponse.json(results);
    }),
    http.post<{ externalId: string }>("*/api/games/:externalId", ({ params, request }) => {
      const status = new URL(request.url).searchParams.get("gameStatus");
      posts.push({ externalId: Number(params.externalId), status });
      return HttpResponse.json(
        aGame({
          id: 400,
          title: "Hades II",
          status: status === "PLAYING" ? "PLAYING" : "WISHLIST",
        }),
        { status: 201 },
      );
    }),
    http.delete<{ id: string }>("*/api/games/:id", ({ params }) => {
      deletes.push(Number(params.id));
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return { searches, posts, deletes };
}

const tvResults: TVSearchResult[] = [
  {
    tmdbId: 95396,
    name: "Severance",
    originalName: "Severance",
    firstAirDate: "2022-02-17",
    posterPath: null,
    libraryId: null,
    libraryTrackingType: null,
  },
  {
    tmdbId: 1399,
    name: "Game of Thrones",
    originalName: "Game of Thrones",
    firstAirDate: "2011-04-17",
    posterPath: null,
    libraryId: 1900,
    libraryTrackingType: "WATCHING",
  },
];

function mockAddTVShow() {
  const searches: string[] = [];
  const posts: { tmdbId: number; trackingType: string | null }[] = [];
  const deletes: number[] = [];

  server.use(
    http.get("*/api/tv-shows/stats", () => HttpResponse.json(tvStats)),
    http.get("*/api/tv-shows/search", ({ request }) => {
      searches.push(new URL(request.url).searchParams.get("query") ?? "");
      return HttpResponse.json(tvResults);
    }),
    http.get("*/api/tv-shows", () => HttpResponse.json(aTVPage([]))),
    http.post<{ tmdbId: string }>("*/api/tv-shows/:tmdbId", ({ params, request }) => {
      const trackingType = new URL(request.url).searchParams.get("trackingType");
      posts.push({ tmdbId: Number(params.tmdbId), trackingType });
      return HttpResponse.json(
        aTVShow({
          id: 500,
          name: "Severance",
          trackingType: trackingType === "WATCHING" ? "WATCHING" : "WISHLIST",
        }),
        { status: 201 },
      );
    }),
    http.delete<{ id: string }>("*/api/tv-shows/:id", ({ params }) => {
      deletes.push(Number(params.id));
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return { searches, posts, deletes };
}

describe("add game", () => {
  it("opens with Ctrl+K, marks owned games and adds a new one with undo", async () => {
    const api = mockAddGame();
    renderApp("/games");

    await screen.findByRole("heading", { name: "Overview" });
    await userEvent.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog", { name: "Add to your library" });
    await userEvent.type(within(dialog).getByRole("searchbox", { name: "Search IGDB" }), "hades");

    const list = await within(dialog).findByRole("list", { name: "Results" });
    const [hadesTwo, hadesOne] = within(list).getAllByRole("listitem");
    if (!hadesTwo || !hadesOne) throw new Error("expected two results");
    expect(within(hadesOne).getByText("Wishlist")).toBeInTheDocument();
    expect(within(hadesOne).getByRole("link", { name: "Open" })).toHaveAttribute(
      "href",
      "/games/library/7",
    );
    expect(api.searches).toEqual(["hades"]);

    await userEvent.click(within(hadesTwo).getByRole("button", { name: "Playing" }));

    expect(await within(hadesTwo).findByText("Added to Playing")).toBeInTheDocument();
    expect(api.posts).toEqual([{ externalId: 5001, status: "PLAYING" }]);

    await userEvent.click(within(hadesTwo).getByRole("button", { name: "Undo" }));

    await waitFor(() => expect(api.deletes).toEqual([400]));
    expect(await within(hadesTwo).findByRole("button", { name: "Wishlist" })).toBeInTheDocument();
  });

  it("asks for at least two letters before searching", async () => {
    const api = mockAddGame();
    renderApp("/games");

    await userEvent.click(await screen.findByRole("button", { name: "Add game" }));
    const dialog = await screen.findByRole("dialog", { name: "Add to your library" });
    await userEvent.type(within(dialog).getByRole("searchbox", { name: "Search IGDB" }), "h");

    expect(
      within(dialog).getByText("Type at least two letters to search IGDB."),
    ).toBeInTheDocument();
    await new Promise((resolve) => setTimeout(resolve, 400));
    expect(api.searches).toEqual([]);
  });
});

describe("add TV show", () => {
  it("opens TMDB search with Ctrl+K on TV pages, marks owned shows and adds one with undo", async () => {
    const api = mockAddTVShow();
    renderApp("/tv-shows");

    await screen.findByRole("heading", { name: "Overview" });
    await userEvent.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog", { name: "Add to your library" });
    expect(within(dialog).getByRole("button", { name: "TV shows" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    await userEvent.type(
      within(dialog).getByRole("searchbox", { name: "Search TMDB" }),
      "severance",
    );

    const list = await within(dialog).findByRole("list", { name: "Results" });
    const [severance, thrones] = within(list).getAllByRole("listitem");
    if (!severance || !thrones) throw new Error("expected two results");
    expect(within(thrones).getByText("Watching")).toBeInTheDocument();
    expect(within(thrones).getByRole("link", { name: "Open" })).toHaveAttribute(
      "href",
      "/tv-shows/library/1900",
    );
    expect(api.searches).toEqual(["severance"]);

    await userEvent.click(within(severance).getByRole("button", { name: "Watching" }));

    expect(await within(severance).findByText("Added to Watching")).toBeInTheDocument();
    expect(api.posts).toEqual([{ tmdbId: 95396, trackingType: "WATCHING" }]);

    await userEvent.click(within(severance).getByRole("button", { name: "Undo" }));

    await waitFor(() => expect(api.deletes).toEqual([500]));
    expect(await within(severance).findByRole("button", { name: "Wishlist" })).toBeInTheDocument();
  });

  it("keeps the text when switching from games to TV shows", async () => {
    const games = mockAddGame();
    const tv = mockAddTVShow();
    renderApp("/games");

    await userEvent.click(await screen.findByRole("button", { name: "Add game" }));
    const dialog = await screen.findByRole("dialog", { name: "Add to your library" });
    await userEvent.type(within(dialog).getByRole("searchbox", { name: "Search IGDB" }), "hades");
    await within(dialog).findByText("Hades II");

    await userEvent.click(within(dialog).getByRole("button", { name: "TV shows" }));

    expect(within(dialog).getByRole("searchbox", { name: "Search TMDB" })).toHaveValue("hades");
    expect(await within(dialog).findByText("Severance")).toBeInTheDocument();
    expect(games.searches).toEqual(["hades"]);
    expect(tv.searches).toEqual(["hades"]);
  });
});

const movieResults: MovieSearchResult[] = [
  {
    tmdbId: 438631,
    title: "Diuna",
    originalTitle: "Dune",
    poster: null,
    releaseDate: "2021-09-15",
    libraryId: null,
  },
  {
    tmdbId: 693134,
    title: "Diuna: Część druga",
    originalTitle: "Dune: Part Two",
    poster: null,
    releaseDate: "2024-02-27",
    libraryId: 1,
  },
];

function mockAddMovie() {
  const searches: string[] = [];
  const posts: number[] = [];
  const deletes: number[] = [];

  server.use(
    http.get("*/api/movies/providers", () => HttpResponse.json([])),
    http.get("*/api/movies/genres", () => HttpResponse.json([])),
    http.get("*/api/movies/search", ({ request }) => {
      searches.push(new URL(request.url).searchParams.get("query") ?? "");
      return HttpResponse.json(movieResults);
    }),
    http.get("*/api/movies", () => HttpResponse.json(aMoviePage([]))),
    http.post<{ tmdbId: string }>("*/api/movies/:tmdbId", ({ params }) => {
      posts.push(Number(params.tmdbId));
      return HttpResponse.json(aMovie({ id: 600, title: "Diuna" }), { status: 201 });
    }),
    http.delete<{ id: string }>("*/api/movies/:id", ({ params }) => {
      deletes.push(Number(params.id));
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return { searches, posts, deletes };
}

describe("add movie", () => {
  it("opens TMDB movie search with Ctrl+K on the watchlist and adds a movie with undo", async () => {
    const api = mockAddMovie();
    renderApp("/movies");

    await screen.findByRole("heading", { name: "Watchlist" });
    await userEvent.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog", { name: "Add to your library" });
    expect(within(dialog).getByRole("button", { name: "Movies" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    await userEvent.type(within(dialog).getByRole("searchbox", { name: "Search TMDB" }), "dune");

    const list = await within(dialog).findByRole("list", { name: "Results" });
    const [dune, duneTwo] = within(list).getAllByRole("listitem");
    if (!dune || !duneTwo) throw new Error("expected two results");
    expect(within(duneTwo).getByText("Dune: Part Two · 2024")).toBeInTheDocument();
    expect(within(duneTwo).getByText("On watchlist")).toBeInTheDocument();
    expect(within(duneTwo).getByRole("link", { name: "Open" })).toHaveAttribute(
      "href",
      "/movies/1",
    );

    await userEvent.click(within(dune).getByRole("button", { name: "Add to watchlist" }));

    expect(await within(dune).findByText("Added to Watchlist")).toBeInTheDocument();
    expect(within(dune).getByRole("link", { name: "Open" })).toHaveAttribute("href", "/movies/600");
    expect(api.posts).toEqual([438631]);

    await userEvent.click(within(dune).getByRole("button", { name: "Undo" }));

    await waitFor(() => expect(api.deletes).toEqual([600]));
    expect(
      await within(dune).findByRole("button", { name: "Add to watchlist" }),
    ).toBeInTheDocument();
  });
});
