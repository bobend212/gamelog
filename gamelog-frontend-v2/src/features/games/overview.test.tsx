import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { components } from "@/api/schema";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

type Game = components["schemas"]["GameResponse"];

const dashboard: components["schemas"]["DashboardResponse"] = {
  stats: {
    totalGames: 336,
    wishlisted: 78,
    backlog: 0,
    playing: 2,
    completed: 147,
    dropped: 100,
    online: 10,
  },
  yearlyCompletions: [],
  recentlyUpdated: [],
};

const gta: Game = {
  id: 110,
  title: "Grand Theft Auto VI",
  status: "PLAYING",
  platform: "PS5",
  imageUrl: "https://images.igdb.com/igdb/image/upload/t_1080p/cocv1v.jpg",
  updatedAt: "2026-11-19T11:50:56+01:00",
};

const hades: Game = {
  id: 7,
  title: "Hades II",
  status: "PLAYING",
  platform: "PC",
  playTime: 12,
  updatedAt: "2026-11-25T20:00:00+01:00",
};

function mockOverview(games: Game[], dashboardResponses: (() => Response)[] = []) {
  let dashboardCalls = 0;
  server.use(
    http.get("*/api/games/dashboard", () => {
      const respond = dashboardResponses[dashboardCalls];
      dashboardCalls += 1;
      return respond ? respond() : HttpResponse.json(dashboard);
    }),
    http.get("*/api/games", ({ request }) =>
      new URL(request.url).searchParams.get("status") === "PLAYING"
        ? HttpResponse.json({
            content: games,
            page: 0,
            size: 20,
            totalElements: games.length,
            totalPages: 1,
          })
        : HttpResponse.json({ detail: "unexpected status filter" }, { status: 400 }),
    ),
  );
  return { dashboardCalls: () => dashboardCalls };
}

describe("games overview", () => {
  it("opens from the root path with the games in progress and compact library counts", async () => {
    mockOverview([gta, hades]);

    renderApp("/");

    expect(await screen.findByRole("heading", { name: "Overview" })).toBeInTheDocument();
    const nowPlaying = screen.getByRole("region", { name: "Now playing" });
    expect(
      await within(nowPlaying).findByRole("heading", { name: "Grand Theft Auto VI" }),
    ).toBeInTheDocument();
    expect(within(nowPlaying).getByRole("heading", { name: "Hades II" })).toBeInTheDocument();
    expect(within(nowPlaying).getByText("PC · 12 h played")).toBeInTheDocument();
    expect(nowPlaying.querySelector("img")?.getAttribute("src")).toBe(
      "https://images.igdb.com/igdb/image/upload/t_cover_big_2x/cocv1v.jpg",
    );

    const library = screen.getByRole("region", { name: "Your library" });
    const items = (await within(library).findAllByRole("listitem")).map((li) => li.textContent);
    expect(items).toEqual([
      "Total336",
      "Backlog0",
      "Wishlist78",
      "Completed147",
      "Online10",
      "Dropped100",
    ]);
  });

  it("says so when nothing is being played", async () => {
    mockOverview([]);

    renderApp("/games");

    expect(
      await screen.findByText("Nothing in progress. Pick something from your backlog."),
    ).toBeInTheDocument();
  });

  it("shows an error for the library counts and loads them again on retry", async () => {
    const mock = mockOverview(
      [gta],
      [() => HttpResponse.json({ detail: "Database is down" }, { status: 500 })],
    );

    renderApp("/games");

    const library = await screen.findByRole("region", { name: "Your library" });
    await userEvent.click(await within(library).findByRole("button", { name: "Try again" }));
    expect(await within(library).findByText("Total")).toBeInTheDocument();
    expect(within(library).getByText("336")).toBeInTheDocument();
    expect(mock.dashboardCalls()).toBe(2);
  });
});
