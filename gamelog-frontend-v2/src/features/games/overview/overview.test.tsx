import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { components } from "@/api/schema";
import type { Game, GameUpdate } from "@/features/games/types";
import { todayIso } from "@/lib/format";
import { aGame, aPage, dashboard } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

const gta = aGame({
  id: 110,
  title: "Grand Theft Auto VI",
  status: "PLAYING",
  platform: "PS5",
  imageUrl: "https://images.igdb.com/igdb/image/upload/t_1080p/cocv1v.jpg",
  updatedAt: "2026-11-19T11:50:56+01:00",
});

const hades = aGame({
  id: 7,
  title: "Hades II",
  status: "PLAYING",
  platform: "PC",
  playTime: 12,
  updatedAt: "2026-11-25T20:00:00+01:00",
});

function isoInDays(days: number) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return todayIso(date);
}

function mockOverview({
  playing = [] as Game[],
  wishlist = [] as Game[],
  dashboardData = dashboard,
  dashboardResponses = [] as (() => Response)[],
} = {}) {
  let dashboardCalls = 0;
  const patches: { id: number; body: GameUpdate }[] = [];
  const syncs: string[] = [];
  const all = [...playing, ...wishlist];

  server.use(
    http.get("*/api/games/dashboard", () => {
      const respond = dashboardResponses[dashboardCalls];
      dashboardCalls += 1;
      return respond ? respond() : HttpResponse.json(dashboardData);
    }),
    http.get("*/api/games", ({ request }) => {
      const status = new URL(request.url).searchParams.get("status");
      if (status === "PLAYING") return HttpResponse.json(aPage(playing));
      if (status === "WISHLIST") return HttpResponse.json(aPage(wishlist));
      return HttpResponse.json({ detail: "unexpected status filter" }, { status: 400 });
    }),
    http.patch<{ id: string }, GameUpdate>("*/api/games/:id", async ({ params, request }) => {
      const id = Number(params.id);
      const body = await request.json();
      patches.push({ id, body });
      return HttpResponse.json({ ...all.find((g) => g.id === id), ...body });
    }),
    http.patch("*/api/sync/games/all", () => {
      syncs.push("ALL");
      return HttpResponse.json(syncResponse);
    }),
    http.patch("*/api/sync/games", ({ request }) => {
      syncs.push(new URL(request.url).searchParams.getAll("status").join(","));
      return HttpResponse.json(syncResponse);
    }),
  );
  return { patches, syncs, dashboardCalls: () => dashboardCalls };
}

const syncResponse: components["schemas"]["SyncResponse"] = {
  itemsProcessed: 41,
  itemsUpdated: 1,
  fieldChanges: [
    { title: "Crowsworn", fieldName: "releaseDate", oldValue: null, newValue: "2027-03-18" },
  ],
};

describe("games overview", () => {
  it("opens from the root path with the games in progress and compact library counts", async () => {
    mockOverview({ playing: [gta, hades] });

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
    expect(items).toEqual(["Total336", "Wishlist78", "Completed147", "Online10", "Dropped100"]);
  });

  it("says so when nothing is being played", async () => {
    mockOverview();

    renderApp("/games");

    expect(
      await screen.findByText("Nothing in progress. Pick something from your wishlist."),
    ).toBeInTheDocument();
  });

  it("shows the wishlist games coming up and the five latest released", async () => {
    const soon = aGame({ id: 20, title: "Crowsworn", releaseDate: isoInDays(3) });
    const released = [5, 40, 90, 200, 400, 800].map((daysAgo, i) =>
      aGame({
        id: 30 + i,
        title: `Released ${daysAgo} days ago`,
        releaseDate: isoInDays(-daysAgo),
      }),
    );
    const api = mockOverview({ wishlist: [soon, ...released] });
    renderApp("/games");

    const comingUp = await screen.findByRole("region", { name: "Coming up" });
    expect(await within(comingUp).findByText("Crowsworn")).toBeInTheDocument();
    expect(within(comingUp).getByText("in 3 days")).toBeInTheDocument();

    const outNow = screen.getByRole("region", { name: "Out now" });
    const titles = within(outNow)
      .getAllByRole("link")
      .map((link) => link.textContent);
    expect(titles).toEqual([
      "Released 5 days ago",
      "Released 40 days ago",
      "Released 90 days ago",
      "Released 200 days ago",
      "Released 400 days ago",
    ]);

    await userEvent.click(
      within(outNow).getAllByRole("button", { name: "Start playing" })[0] as HTMLElement,
    );
    await waitFor(() => expect(api.patches).toEqual([{ id: 30, body: { status: "PLAYING" } }]));
  });

  it("shows hours played and completions per year as games or hours", async () => {
    mockOverview({
      dashboardData: {
        ...dashboard,
        yearlyCompletions: [
          { year: 2026, count: 7, hours: 120 },
          { year: 2025, count: 15, hours: 221 },
        ],
      },
    });
    renderApp("/games");

    const panel = await screen.findByRole("region", { name: "Games and hours" });
    expect(await within(panel).findByText("3,274 h")).toBeInTheDocument();
    expect(within(panel).getByText("147 games")).toBeInTheDocument();
    expect(within(panel).getByText("2,763 h")).toBeInTheDocument();
    expect(within(panel).getByText("100 games")).toBeInTheDocument();
    expect(within(panel).getByText("492 h")).toBeInTheDocument();

    const chart = within(panel).getByRole("img", {
      name: "2025: 15 games, 221 h; 2026: 7 games, 120 h",
    });
    expect(within(chart).getByText("15")).toBeInTheDocument();

    await userEvent.click(within(panel).getByRole("button", { name: "hours" }));
    expect(within(chart).getByText("221")).toBeInTheDocument();
  });

  it("syncs playing and wishlist games with IGDB by default and lists the changes", async () => {
    const api = mockOverview();
    renderApp("/games");

    await userEvent.click(await screen.findByRole("button", { name: "Sync" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with IGDB" });
    await userEvent.click(
      within(dialog).getByRole("button", { name: "Sync playing and wishlist" }),
    );

    expect(await within(dialog).findByText("Checked 41 games, 1 updated.")).toBeInTheDocument();
    expect(within(dialog).getByText("releaseDate: empty → 2027-03-18")).toBeInTheDocument();
    expect(api.syncs).toEqual(["PLAYING,WISHLIST"]);
  });

  it("offers all games second and syncs them when picked", async () => {
    const api = mockOverview();
    renderApp("/games");

    await userEvent.click(await screen.findByRole("button", { name: "Sync" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with IGDB" });
    await userEvent.click(within(dialog).getByRole("combobox", { name: "Games to sync" }));
    const options = (await screen.findAllByRole("option")).map((o) => o.textContent);
    expect(options.slice(0, 2)).toEqual(["Playing and wishlist", "All games"]);
    await userEvent.click(screen.getByRole("option", { name: "All games" }));
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync all games" }));

    await within(dialog).findByText("Checked 41 games, 1 updated.");
    expect(api.syncs).toEqual(["ALL"]);
  });

  it("syncs a single status when one is picked", async () => {
    const api = mockOverview();
    renderApp("/games");

    await userEvent.click(await screen.findByRole("button", { name: "Sync" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with IGDB" });
    await userEvent.click(within(dialog).getByRole("combobox", { name: "Games to sync" }));
    await userEvent.click(await screen.findByRole("option", { name: "Wishlist" }));
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync wishlist" }));

    await within(dialog).findByText("Checked 41 games, 1 updated.");
    expect(api.syncs).toEqual(["WISHLIST"]);
  });

  it("shows an error for the library counts and loads them again on retry", async () => {
    const mock = mockOverview({
      playing: [gta],
      dashboardResponses: [
        () => HttpResponse.json({ detail: "Database is down" }, { status: 500 }),
      ],
    });

    renderApp("/games");

    const library = await screen.findByRole("region", { name: "Your library" });
    await userEvent.click(await within(library).findByRole("button", { name: "Try again" }));
    expect(await within(library).findByText("Total")).toBeInTheDocument();
    expect(within(library).getByText("336")).toBeInTheDocument();
    expect(mock.dashboardCalls()).toBe(2);
  });
});
