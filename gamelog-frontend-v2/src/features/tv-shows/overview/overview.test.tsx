import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { components } from "@/api/schema";
import { formatDate, todayIso } from "@/lib/format";
import { aTVPage, aTVShow, type TVShowFixture, tvStats } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

function isoInDays(days: number) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return todayIso(date);
}

const theBear = aTVShow({
  id: 1,
  name: "The Bear",
  numberOfEpisodes: 28,
  totalWatchedEpisodes: 20,
  nextEpisode: "S03:E03",
  nextEpisodeAired: true,
});
const ringsOfPower = aTVShow({
  id: 2,
  name: "The Rings of Power",
  numberOfEpisodes: 24,
  totalWatchedEpisodes: 16,
  nextEpisode: "S03:E01",
});
const slowHorses = aTVShow({
  id: 3,
  name: "Slow Horses",
  trackingType: "UP_TO_DATE",
  numberOfEpisodes: 30,
  totalWatchedEpisodes: 24,
  airedEpisodes: 30,
  nextEpisode: "S05:E01",
  nextEpisodeAired: true,
});
const wednesday = aTVShow({
  id: 4,
  name: "Wednesday",
  trackingType: "UP_TO_DATE",
  nextEpisode: "S03:E01",
});
const thePitt = aTVShow({
  id: 5,
  name: "The Pitt",
  trackingType: "UP_TO_DATE",
  nextEpisode: "S03:E01",
  nextEpisodeAirDate: isoInDays(41),
});
const tulsaKing = aTVShow({
  id: 7,
  name: "Tulsa King",
  trackingType: "UP_TO_DATE",
  numberOfEpisodes: 10,
  totalWatchedEpisodes: 6,
  airedEpisodes: 6,
  nextEpisode: "S04:E07",
  nextEpisodeAirDate: isoInDays(1),
});
const andor = aTVShow({ id: 6, name: "Andor", trackingType: "UP_TO_DATE" });

const syncResponse: components["schemas"]["SyncResponse"] = {
  itemsProcessed: 157,
  itemsUpdated: 1,
  fieldChanges: [
    { title: "Slow Horses - New Season", fieldName: "Season 6", oldValue: "", newValue: "6" },
  ],
};

function mockOverview(
  shows: TVShowFixture[] = [
    theBear,
    ringsOfPower,
    slowHorses,
    wednesday,
    thePitt,
    andor,
    tulsaKing,
  ],
) {
  const syncs: string[] = [];

  server.use(
    http.get("*/api/tv-shows/stats", () => HttpResponse.json(tvStats)),
    http.get("*/api/tv-shows", ({ request }) => {
      const type = new URL(request.url).searchParams.get("trackingType");
      return HttpResponse.json(aTVPage(shows.filter((s) => !type || s.trackingType === type)));
    }),
    http.patch("*/api/sync/tv-shows/all", () => {
      syncs.push("ALL");
      return HttpResponse.json(syncResponse);
    }),
    http.patch("*/api/sync/tv-shows", ({ request }) => {
      syncs.push(new URL(request.url).searchParams.get("trackingType") ?? "");
      return HttpResponse.json(syncResponse);
    }),
  );
  return { syncs };
}

async function rowsOf(name: string) {
  const region = await screen.findByRole("region", { name });
  const rows = await within(region).findAllByRole("listitem");
  return rows.map((row) => row.textContent);
}

describe("TV shows overview", () => {
  it("shows what is being watched, the library counts, new episodes and returning shows", async () => {
    mockOverview();
    renderApp("/tv-shows");

    expect(await screen.findByRole("heading", { name: "Overview" })).toBeInTheDocument();
    const watching = screen.getByRole("region", { name: "Continue watching" });
    const bear = await within(watching).findByRole("link", { name: /The Bear/ });
    expect(bear).toHaveAttribute("href", "/tv-shows/library/1");
    expect(within(bear).getByText("Next S03E03")).toBeInTheDocument();
    expect(within(bear).getByText("20 of 28 episodes")).toBeInTheDocument();
    const rings = within(watching).getByRole("link", { name: /The Rings of Power/ });
    expect(within(rings).getByText("Next S03E01 · date TBA")).toBeInTheDocument();
    expect(within(watching).queryByRole("link", { name: /See all/ })).not.toBeInTheDocument();

    expect(await rowsOf("Your library")).toEqual([
      "Total157",
      "Watching28",
      "Up to date13",
      "Completed67",
      "On hold6",
      "Dropped10",
      "Wishlist33",
    ]);
    expect(await rowsOf("New episodes")).toEqual(["Slow HorsesNext S05E016 new"]);
    expect(await rowsOf("Coming back")).toEqual([
      `Tulsa KingS04E07 · ${formatDate(isoInDays(1))}Tomorrow`,
      `The PittSeason 3 · ${formatDate(isoInDays(41))}in 41 days`,
      "WednesdaySeason 3 · Date TBA",
    ]);
  });

  it("shows the six latest watched shows and links to all of them", async () => {
    mockOverview(
      Array.from({ length: 8 }, (_, i) =>
        aTVShow({ id: 100 + i, name: `Show ${i + 1}`, numberOfEpisodes: 10 }),
      ),
    );
    renderApp("/tv-shows");

    expect(await rowsOf("Continue watching")).toHaveLength(6);
    const watching = screen.getByRole("region", { name: "Continue watching" });
    expect(within(watching).getByRole("link", { name: "See all 8" })).toHaveAttribute(
      "href",
      "/tv-shows/library?type=WATCHING",
    );
  });

  it("opens the library filtered by a count", async () => {
    mockOverview();
    const { router } = renderApp("/tv-shows");

    const library = await screen.findByRole("region", { name: "Your library" });
    await userEvent.click(await within(library).findByRole("link", { name: /On hold/ }));

    expect(await screen.findByRole("heading", { name: "Library" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/tv-shows/library");
    expect(router.state.location.search).toEqual({ type: "ON_HOLD" });
    expect(within(library).getByRole("link", { name: /Total/ })).toHaveAttribute(
      "href",
      "/tv-shows/library?type=ALL",
    );
  });

  it("says so when nothing is in progress, new or announced", async () => {
    mockOverview([andor]);
    renderApp("/tv-shows");

    expect(
      await screen.findByText("Nothing in progress. Pick something from your wishlist."),
    ).toBeInTheDocument();
    expect(
      await screen.findByText("You are up to date. Sync with TMDB to check for new episodes."),
    ).toBeInTheDocument();
    expect(screen.getByText("No new seasons announced.")).toBeInTheDocument();
  });

  it("syncs all TV shows with TMDB by default", async () => {
    const api = mockOverview();
    renderApp("/tv-shows");

    await userEvent.click(await screen.findByRole("button", { name: "Sync" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with TMDB" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync all TV shows" }));

    expect(await within(dialog).findByText("Checked 157 TV shows, 1 updated.")).toBeInTheDocument();
    expect(within(dialog).getByText("Season 6: empty → 6")).toBeInTheDocument();
    expect(api.syncs).toEqual(["ALL"]);
  });

  it("syncs a single status when one is picked", async () => {
    const api = mockOverview();
    renderApp("/tv-shows");

    await userEvent.click(await screen.findByRole("button", { name: "Sync" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with TMDB" });
    await userEvent.click(within(dialog).getByRole("combobox", { name: "TV shows to sync" }));
    await userEvent.click(await screen.findByRole("option", { name: "Up to date" }));
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync up to date" }));

    await within(dialog).findByText("Checked 157 TV shows, 1 updated.");
    expect(api.syncs).toEqual(["UP_TO_DATE"]);
  });
});
