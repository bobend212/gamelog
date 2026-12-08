import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import { aPage, aTVPage, dashboard, tvStats } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

const noGames = {
  ...dashboard,
  stats: { totalGames: 0, wishlisted: 0, playing: 0, completed: 0, dropped: 0, online: 0 },
};
const noShows = {
  total: 0,
  watching: 0,
  upToDate: 0,
  completed: 0,
  onHold: 0,
  dropped: 0,
  wishlist: 0,
};

function mockGames(stats = noGames) {
  server.use(
    http.get("*/api/games/dashboard", () => HttpResponse.json(stats)),
    http.get("*/api/games", () => HttpResponse.json(aPage([]))),
  );
}

function mockShows(stats = noShows) {
  server.use(
    http.get("*/api/tv-shows/stats", () => HttpResponse.json(stats)),
    http.get("*/api/tv-shows/providers", () => HttpResponse.json([])),
    http.get("*/api/vod-providers", () => HttpResponse.json([])),
    http.get("*/api/tv-shows", () => HttpResponse.json(aTVPage([]))),
  );
}

describe("empty library", () => {
  it("welcomes a new account on the games overview and opens the add dialog", async () => {
    mockGames();
    renderApp("/games");

    expect(
      await screen.findByRole("heading", { name: "Start your game library" }),
    ).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Now playing" })).not.toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Your library" })).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Add your first game" }));

    const dialog = await screen.findByRole("dialog", { name: "Add to your library" });
    expect(within(dialog).getByRole("searchbox", { name: "Search IGDB" })).toBeInTheDocument();
  });

  it("welcomes a new account in the games library", async () => {
    mockGames();
    renderApp("/games/library");

    expect(
      await screen.findByRole("heading", { name: "Start your game library" }),
    ).toBeInTheDocument();
    expect(screen.queryByText("No games match")).not.toBeInTheDocument();
  });

  it("keeps the no match message when only the filter is empty", async () => {
    mockGames(dashboard);
    renderApp("/games/library?status=ONLINE");

    expect(await screen.findByText("No games match")).toBeInTheDocument();
    expect(
      screen.queryByRole("heading", { name: "Start your game library" }),
    ).not.toBeInTheDocument();
  });

  it("welcomes a new account on the TV overview and opens the add dialog on TMDB", async () => {
    mockShows();
    renderApp("/tv-shows");

    expect(
      await screen.findByRole("heading", { name: "Start tracking TV shows" }),
    ).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Continue watching" })).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Add your first show" }));

    const dialog = await screen.findByRole("dialog", { name: "Add to your library" });
    expect(within(dialog).getByRole("searchbox", { name: "Search TMDB" })).toBeInTheDocument();
  });

  it("welcomes a new account in the TV library", async () => {
    mockShows();
    renderApp("/tv-shows/library");

    expect(
      await screen.findByRole("heading", { name: "Start tracking TV shows" }),
    ).toBeInTheDocument();
  });

  it("keeps the no match message when only Watching is empty", async () => {
    mockShows({ ...tvStats, watching: 0 });
    renderApp("/tv-shows/library");

    expect(await screen.findByText("No TV shows match")).toBeInTheDocument();
    expect(
      screen.queryByRole("heading", { name: "Start tracking TV shows" }),
    ).not.toBeInTheDocument();
  });
});
