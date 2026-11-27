import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { components } from "@/api/schema";
import { todayIso } from "@/lib/format";
import { aMovie, aMoviePage, type MovieFixture } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

function isoInDays(days: number) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return todayIso(date);
}

const dune = aMovie({
  id: 1,
  tmdbId: 693134,
  title: "Diuna: Część druga",
  originalTitle: "Dune: Part Two",
  releaseDate: "2024-02-27",
  runtime: 167,
  genres: ["Sci-Fi", "Przygodowy"],
  vodProviders: ["/max.png;HBO Max", "/netflix.png;Netflix"],
  overview: "Paul Atryda jednoczy siły z Fremenami.",
});
const shrek = aMovie({
  id: 2,
  title: "Shrek",
  releaseDate: "2001-05-18",
  vodProviders: ["/netflix.png;Netflix"],
});
const doomsday = aMovie({
  id: 3,
  title: "Avengers: Doomsday",
  releaseDate: isoInDays(19),
  status: "Post Production",
});

const providers: components["schemas"]["VodProviderResponse"][] = [
  { name: "Netflix", logoPath: "/netflix.png", count: 2 },
  { name: "HBO Max", logoPath: "/max.png", count: 1 },
  { name: "Polsat Box Go", logoPath: "/polsat.png", count: 5 },
];

function mockMovies(movies: MovieFixture[] = [dune, shrek, doomsday]) {
  const listRequests: URLSearchParams[] = [];
  const requests: string[] = [];
  const deletes: number[] = [];
  const today = todayIso();

  server.use(
    http.get("*/api/movies/providers", () => HttpResponse.json(providers)),
    http.get("*/api/movies", ({ request }) => {
      const params = new URL(request.url).searchParams;
      listRequests.push(params);
      const availability = params.get("availability");
      const provider = params.get("provider") ?? "";
      const q = (params.get("search") ?? "").toLowerCase();
      return HttpResponse.json(
        aMoviePage(
          movies.filter(
            (m) =>
              (availability !== "RELEASED" || (m.releaseDate ?? "9999") <= today) &&
              (availability !== "UPCOMING" || (m.releaseDate ?? "9999") > today) &&
              (!provider || m.vodProviders.some((p) => p.endsWith(`;${provider}`))) &&
              m.title.toLowerCase().includes(q),
          ),
        ),
      );
    }),
    http.get<{ id: string }>("*/api/movies/:id", ({ params }) =>
      HttpResponse.json(movies.find((m) => m.id === Number(params.id))),
    ),
    http.patch<{ id: string }>("*/api/sync/movies/:id", ({ params }) => {
      requests.push(`sync ${params.id}`);
      return HttpResponse.json({
        itemsProcessed: 1,
        itemsUpdated: 1,
        fieldChanges: [
          {
            title: "Diuna: Część druga",
            fieldName: "VOD Providers",
            oldValue: "[Netflix]",
            newValue: "[HBO Max, Netflix]",
          },
        ],
      });
    }),
    http.patch("*/api/sync/movies", () => {
      requests.push("sync all");
      return HttpResponse.json({ itemsProcessed: 212, itemsUpdated: 3, fieldChanges: [] });
    }),
    http.delete<{ id: string }>("*/api/movies/:id", ({ params }) => {
      deletes.push(Number(params.id));
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return { listRequests, requests, deletes };
}

describe("movies watchlist", () => {
  it("lists released movies with where to watch and the movies coming soon", async () => {
    const api = mockMovies();
    renderApp("/movies");

    expect(await screen.findByRole("heading", { name: "Watchlist" })).toBeInTheDocument();
    const card = await screen.findByRole("link", { name: /Diuna: Część druga/ });
    expect(card).toHaveAttribute("href", "/movies/1");
    expect(within(card).getByText("Dune: Part Two")).toBeInTheDocument();
    expect(within(card).getByText("2024 · Sci-Fi, Przygodowy")).toBeInTheDocument();
    expect(within(card).getByText("On Netflix, HBO Max")).toBeInTheDocument();
    expect(screen.getByText("Showing 2 of 2 released movies")).toBeInTheDocument();

    const comingSoon = await screen.findByRole("region", { name: "Coming soon" });
    const upcoming = within(comingSoon).getByRole("link", { name: /Avengers: Doomsday/ });
    expect(within(upcoming).getByText("in 19 days")).toBeInTheDocument();
    expect(api.listRequests.map((p) => p.get("availability")).sort()).toEqual([
      "RELEASED",
      "UPCOMING",
    ]);
  });

  it("filters by streaming service and hides the movies coming soon", async () => {
    const api = mockMovies();
    const { router } = renderApp("/movies");

    await screen.findByRole("link", { name: /Shrek/ });
    expect(await screen.findByRole("combobox", { name: "More services" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /^Polsat Box Go/ })).not.toBeInTheDocument();
    await userEvent.click(await screen.findByRole("button", { name: /^HBO Max/ }));

    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /Shrek/ })).not.toBeInTheDocument(),
    );
    expect(screen.getByRole("link", { name: /Diuna: Część druga/ })).toBeInTheDocument();
    expect(screen.getByText("1 movie on HBO Max")).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Coming soon" })).not.toBeInTheDocument();
    expect(api.listRequests.at(-1)?.get("provider")).toBe("HBO Max");
    expect(router.state.location.search).toEqual({ provider: "HBO Max" });
  });

  it("shows a service picked from More as a selected chip", async () => {
    mockMovies();
    renderApp("/movies?provider=Polsat%20Box%20Go");

    expect(await screen.findByRole("button", { name: /^Polsat Box Go/ })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    expect(screen.queryByRole("combobox", { name: "More services" })).not.toBeInTheDocument();
  });

  it("says so when the watchlist is empty", async () => {
    mockMovies([]);
    renderApp("/movies");

    expect(await screen.findByText("Your watchlist is empty")).toBeInTheDocument();
  });

  it("syncs streaming services for all movies", async () => {
    const api = mockMovies();
    renderApp("/movies");

    await userEvent.click(await screen.findByRole("button", { name: "Sync" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with TMDB" });
    expect(within(dialog).queryByRole("combobox")).not.toBeInTheDocument();
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync all movies" }));

    expect(await within(dialog).findByText("Checked 212 movies, 3 updated.")).toBeInTheDocument();
    expect(api.requests).toEqual(["sync all"]);
  });
});

describe("movie page", () => {
  it("shows the movie and where to watch it and refreshes it from TMDB", async () => {
    const api = mockMovies();
    renderApp("/movies/1");

    expect(
      await screen.findByRole("heading", { name: "Diuna: Część druga", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText("Dune: Part Two")).toBeInTheDocument();
    expect(screen.getByText("2024 · 2 h 47 min")).toBeInTheDocument();
    expect(screen.getByText("27 Feb 2024")).toBeInTheDocument();
    const where = screen.getByRole("region", { name: "Where to watch" });
    expect(
      within(where)
        .getAllByRole("listitem")
        .map((li) => li.textContent),
    ).toEqual(["HBO Max", "Netflix"]);
    expect(screen.getByText("Paul Atryda jednoczy siły z Fremenami.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "View on TMDB" })).toHaveAttribute(
      "href",
      "https://www.themoviedb.org/movie/693134",
    );

    await userEvent.click(screen.getByRole("button", { name: "Refresh from TMDB" }));

    expect(await screen.findByText("Updated VOD Providers")).toBeInTheDocument();
    expect(api.requests).toEqual(["sync 1"]);
  });

  it("shows when a movie comes out and that it is not streaming yet", async () => {
    mockMovies();
    renderApp("/movies/3");

    expect(
      await screen.findByRole("heading", { name: "Avengers: Doomsday", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText(/\(in 19 days\)$/)).toBeInTheDocument();
    expect(screen.getByText("Not on any streaming service in Poland yet.")).toBeInTheDocument();
  });

  it("removes a movie with undo and does not delete it", async () => {
    const api = mockMovies();
    const { router } = renderApp("/movies/1");

    await userEvent.click(await screen.findByRole("button", { name: "Remove from watchlist" }));

    expect(
      await screen.findByText("Diuna: Część druga removed from your watchlist"),
    ).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/movies");
    await userEvent.click(screen.getByRole("button", { name: "Undo" }));

    expect(await screen.findByRole("link", { name: /Diuna: Część druga/ })).toBeInTheDocument();
    expect(api.deletes).toEqual([]);
  });
});
