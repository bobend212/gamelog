import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { components } from "@/api/schema";
import { todayIso } from "@/lib/format";
import { aMovie, aMoviePage, hboMax, type MovieFixture, netflix } from "@/test/fixtures";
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
  releaseDatePl: "2024-02-29",
  digitalReleaseDate: "2024-04-16",
  runtime: 167,
  genres: ["Sci-Fi", "Przygodowy"],
  vodProviders: [hboMax, netflix],
  overview: "Paul Atryda jednoczy siły z Fremenami.",
  trailerKey: "U2Qp5pL3ovA",
  backdrops: ["/arrakis.jpg", "/harkonnen.jpg", "/sietch.jpg"],
});
const shrek = aMovie({
  id: 2,
  title: "Shrek",
  releaseDate: "2001-05-18",
  vodProviders: [netflix],
});
const doomsday = aMovie({
  id: 3,
  title: "Avengers: Doomsday",
  releaseDate: isoInDays(19),
  status: "Post Production",
});

const providers: components["schemas"]["VodProviderCountResponse"][] = [
  { ...netflix, count: 2 },
  { ...hboMax, count: 1 },
  { id: 2363, name: "Polsat Box Go", logoPath: "/polsat.png", count: 5 },
];

const genres: components["schemas"]["MovieGenreResponse"][] = [
  { id: 878, name: "Sci-Fi", count: 2 },
  { id: 12, name: "Przygodowy", count: 1 },
  { id: 35, name: "Komedia", count: 1 },
  { id: 18, name: "Dramat", count: 1 },
  { id: 28, name: "Akcja", count: 1 },
  { id: 53, name: "Thriller", count: 1 },
  { id: 27, name: "Horror", count: 1 },
  { id: 80, name: "Kryminał", count: 1 },
  { id: 37, name: "Western", count: 1 },
];

function mockMovies(movies: MovieFixture[] = [dune, shrek, doomsday], subscribed: number[] = []) {
  const listRequests: URLSearchParams[] = [];
  const providerRequests: (string | null)[] = [];
  const genreRequests: (string | null)[] = [];
  const requests: string[] = [];
  const deletes: number[] = [];
  const today = todayIso();

  server.use(
    http.get("*/api/movies/providers", ({ request }) => {
      providerRequests.push(new URL(request.url).searchParams.get("genre"));
      return HttpResponse.json(providers);
    }),
    http.get("*/api/movies/genres", ({ request }) => {
      const params = new URL(request.url).searchParams;
      genreRequests.push(
        params.get("subscribed") === "true" ? "subscribed" : params.get("provider"),
      );
      return HttpResponse.json(genres);
    }),
    http.get("*/api/vod-providers", () =>
      HttpResponse.json(
        [netflix, hboMax].map((service) => ({
          ...service,
          subscribed: subscribed.includes(service.id),
        })),
      ),
    ),
    http.get("*/api/movies", ({ request }) => {
      const params = new URL(request.url).searchParams;
      listRequests.push(params);
      const availability = params.get("availability");
      const provider = Number(params.get("provider"));
      const mine = params.get("subscribed") === "true";
      const genre = genres.find((g) => String(g.id) === params.get("genre"))?.name;
      const q = (params.get("search") ?? "").toLowerCase();
      return HttpResponse.json(
        aMoviePage(
          movies.filter(
            (m) =>
              (availability !== "RELEASED" || (m.releaseDate ?? "9999") <= today) &&
              (availability !== "UPCOMING" || (m.releaseDate ?? "9999") > today) &&
              (!provider || m.vodProviders.some((p) => p.id === provider)) &&
              (!mine || m.vodProviders.some((p) => subscribed.includes(p.id))) &&
              (!genre || m.genres.includes(genre)) &&
              m.title.toLowerCase().includes(q),
          ),
        ),
      );
    }),
    http.get<{ id: string }>("*/api/movies/:id", ({ params, request }) => {
      const movie = movies.find((m) => m.id === Number(params.id));
      const original = new URL(request.url).searchParams.get("language") === "ORIGINAL";
      return HttpResponse.json(
        movie && original ? { ...movie, overview: "Paul Atreides unites with the Fremen." } : movie,
      );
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
  return { listRequests, providerRequests, genreRequests, requests, deletes };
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
    expect(api.listRequests.map((p) => p.get("language"))).toEqual(["PL", "PL"]);
  });

  it("sorts the watchlist and shows it as a table", async () => {
    const api = mockMovies();
    const { router } = renderApp("/movies");
    const released = () =>
      api.listRequests.filter((p) => p.get("availability") === "RELEASED").at(-1);

    await screen.findByRole("link", { name: /Diuna: Część druga/ });
    expect(released()?.get("sortBy")).toBe("RELEASE_DATE");
    expect(released()?.get("sortDirection")).toBe("DESC");

    await userEvent.click(screen.getByRole("combobox", { name: "Sort by" }));
    await userEvent.click(await screen.findByRole("option", { name: "Date added" }));

    await waitFor(() => expect(released()?.get("sortBy")).toBe("CREATED_AT"));
    expect(released()?.get("sortDirection")).toBe("DESC");

    await userEvent.click(screen.getByRole("button", { name: "Sorted descending" }));
    await waitFor(() => expect(released()?.get("sortDirection")).toBe("ASC"));

    await userEvent.click(screen.getByRole("button", { name: "List view" }));

    const table = await screen.findByRole("table");
    const row = within(table).getByRole("row", { name: /Diuna: Część druga/ });
    expect(within(row).getByRole("link", { name: "Diuna: Część druga" })).toHaveAttribute(
      "href",
      "/movies/1",
    );
    expect(within(row).getByText("Dune: Part Two · 2024")).toBeInTheDocument();
    expect(within(row).getByText("Sci-Fi, Przygodowy")).toBeInTheDocument();
    expect(within(row).getByText("On Netflix, HBO Max")).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Coming soon" })).toBeInTheDocument();
    expect(router.state.location.search).toEqual({ sort: "CREATED_AT", dir: "ASC", view: "list" });
  });

  it("shows original titles and asks for world dates in the original language", async () => {
    const api = mockMovies();
    renderApp("/movies");

    const card = await screen.findByRole("link", { name: /Diuna: Część druga/ });
    expect(card).toHaveTextContent("Diuna: Część drugaDune: Part Two");
    const sidebar = within(screen.getByRole("complementary"));
    expect(sidebar.getByRole("button", { name: "Polish" })).toHaveAttribute("aria-pressed", "true");
    await userEvent.click(sidebar.getByRole("button", { name: "Original" }));

    await waitFor(() =>
      expect(screen.getByRole("link", { name: /Diuna: Część druga/ })).toHaveTextContent(
        "Dune: Part TwoDiuna: Część druga",
      ),
    );
    await waitFor(() =>
      expect(api.listRequests.filter((p) => p.get("language") === "ORIGINAL")).toHaveLength(2),
    );
    expect(localStorage.getItem("content-language")).toBe("ORIGINAL");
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
    expect(api.listRequests.at(-1)?.get("provider")).toBe("1899");
    await waitFor(() => expect(api.genreRequests).toContain("1899"));
    expect(router.state.location.search).toEqual({ provider: 1899 });
  });

  it("filters by my services with their count and hides the movies coming soon", async () => {
    const api = mockMovies([dune, shrek, doomsday], [hboMax.id]);
    const { router } = renderApp("/movies");

    await screen.findByRole("link", { name: /Shrek/ });
    const services = screen.getByRole("group", { name: "Where to watch" });
    const mine = await within(services).findByRole("button", { name: /^My services/ });
    await waitFor(() => expect(mine).toHaveTextContent("My services1"));
    await userEvent.click(mine);

    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /Shrek/ })).not.toBeInTheDocument(),
    );
    expect(screen.getByRole("link", { name: /Diuna: Część druga/ })).toBeInTheDocument();
    expect(screen.getByText("1 movie on your services")).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Coming soon" })).not.toBeInTheDocument();
    expect(api.listRequests.at(-1)?.get("subscribed")).toBe("true");
    expect(api.listRequests.at(-1)?.get("provider")).toBeNull();
    await waitFor(() => expect(api.genreRequests).toContain("subscribed"));
    expect(router.state.location.search).toEqual({ provider: "mine" });
  });

  it("offers my services only once a service is subscribed", async () => {
    mockMovies();
    renderApp("/movies");

    const services = await screen.findByRole("group", { name: "Where to watch" });
    await waitFor(() =>
      expect(within(services).getByRole("button", { name: /^HBO Max/ })).toBeInTheDocument(),
    );
    expect(
      within(services).queryByRole("button", { name: /^My services/ }),
    ).not.toBeInTheDocument();
  });

  it("filters by genre with service counts for that genre and keeps its movies coming soon", async () => {
    const api = mockMovies([dune, shrek, { ...doomsday, genres: ["Sci-Fi"] }]);
    const { router } = renderApp("/movies");

    const genreChips = await screen.findByRole("group", { name: "Genre" });
    await waitFor(() =>
      expect(
        within(genreChips)
          .getAllByRole("button")
          .map((b) => b.textContent),
      ).toEqual([
        "All",
        "Sci-Fi2",
        "Przygodowy1",
        "Komedia1",
        "Dramat1",
        "Akcja1",
        "Thriller1",
        "Horror1",
        "Kryminał1",
      ]),
    );
    expect(screen.getByRole("combobox", { name: "More genres" })).toBeInTheDocument();

    await userEvent.click(within(genreChips).getByRole("button", { name: /^Sci-Fi/ }));

    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /Shrek/ })).not.toBeInTheDocument(),
    );
    expect(screen.getByRole("link", { name: /Diuna: Część druga/ })).toBeInTheDocument();
    expect(screen.getByText("1 movie in Sci-Fi")).toBeInTheDocument();
    const comingSoon = await screen.findByRole("region", { name: "Coming soon" });
    expect(
      within(comingSoon).getByRole("link", { name: /Avengers: Doomsday/ }),
    ).toBeInTheDocument();
    expect(
      api.listRequests
        .filter((p) => p.get("genre") === "878")
        .map((p) => p.get("availability"))
        .sort(),
    ).toEqual(["RELEASED", "UPCOMING"]);
    await waitFor(() => expect(api.providerRequests).toContain("878"));
    expect(router.state.location.search).toEqual({ genre: 878 });
  });

  it("shows a service picked from More as a selected chip", async () => {
    mockMovies();
    renderApp("/movies?provider=2363");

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

  it("syncs all movies from TMDB", async () => {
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
  it("shows the movie and where to watch it without a refresh or a TMDB link", async () => {
    mockMovies();
    renderApp("/movies/1");

    expect(
      await screen.findByRole("heading", { name: "Diuna: Część druga", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText("Dune: Part Two")).toBeInTheDocument();
    expect(screen.getByText("2024 · 2 h 47 min")).toBeInTheDocument();
    expect(screen.getByText("29 Feb 2024")).toBeInTheDocument();
    expect(screen.getByText("16 Apr 2024 · Poland TBA")).toBeInTheDocument();
    const where = screen.getByRole("region", { name: "Where to watch" });
    expect(
      within(where)
        .getAllByRole("listitem")
        .map((li) => li.textContent),
    ).toEqual(["HBO Max", "Netflix"]);
    expect(screen.getByText("Paul Atryda jednoczy siły z Fremenami.")).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "View on TMDB" })).not.toBeInTheDocument();

    expect(screen.queryByRole("button", { name: "Refresh from TMDB" })).not.toBeInTheDocument();
  });

  it("shows when a movie comes out and that it is not streaming yet", async () => {
    mockMovies();
    renderApp("/movies/3");

    expect(
      await screen.findByRole("heading", { name: "Avengers: Doomsday", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText(/\(in 19 days\) · Poland TBA$/)).toBeInTheDocument();
    expect(screen.getByText("Not on any streaming service in Poland yet.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Trailer" })).not.toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: "Images" })).not.toBeInTheDocument();
  });

  it("plays the trailer and browses the images", async () => {
    mockMovies();
    renderApp("/movies/1");

    await userEvent.click(await screen.findByRole("button", { name: "Trailer" }));
    const player = await screen.findByTitle("Diuna: Część druga trailer");
    expect(player).toHaveAttribute(
      "src",
      "https://www.youtube-nocookie.com/embed/U2Qp5pL3ovA?autoplay=1",
    );
    expect(player).not.toHaveFocus();
    await userEvent.keyboard("{Escape}");
    await waitFor(() =>
      expect(screen.queryByTitle("Diuna: Część druga trailer")).not.toBeInTheDocument(),
    );

    const images = screen.getByRole("region", { name: "Images" });
    expect(within(images).getAllByRole("listitem")).toHaveLength(3);
    await userEvent.click(within(images).getByRole("button", { name: "Open image 2 of 3" }));
    expect(await screen.findByRole("img", { name: "Diuna: Część druga, still 2" })).toHaveAttribute(
      "src",
      "https://image.tmdb.org/t/p/w1280/harkonnen.jpg",
    );

    await userEvent.click(screen.getByRole("button", { name: "Next" }));
    expect(screen.getByText("Diuna: Część druga · Image 3 of 3")).toBeInTheDocument();
    await userEvent.keyboard("{ArrowRight}");
    expect(screen.getByRole("img", { name: "Diuna: Część druga, still 1" })).toHaveAttribute(
      "src",
      "https://image.tmdb.org/t/p/w1280/arrakis.jpg",
    );
    await userEvent.click(screen.getByRole("button", { name: "Previous" }));
    expect(screen.getByText("Diuna: Część druga · Image 3 of 3")).toBeInTheDocument();
  });

  it("switches the title, overview and release dates to the original language", async () => {
    mockMovies();
    renderApp("/movies/1");

    await screen.findByRole("heading", { name: "Diuna: Część druga", level: 1 });
    await userEvent.click(
      within(screen.getByRole("complementary")).getByRole("button", { name: "Original" }),
    );

    expect(
      await screen.findByRole("heading", { name: "Dune: Part Two", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText("Diuna: Część druga")).toBeInTheDocument();
    expect(await screen.findByText("Paul Atreides unites with the Fremen.")).toBeInTheDocument();
    expect(screen.getByText("27 Feb 2024")).toBeInTheDocument();
    expect(screen.getByText("16 Apr 2024")).toBeInTheDocument();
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
