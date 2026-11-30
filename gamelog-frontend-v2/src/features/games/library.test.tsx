import { act, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { toast } from "sonner";
import { describe, expect, it } from "vitest";
import type { Game, GameUpdate } from "@/features/games/types";
import { todayIso } from "@/lib/format";
import { aGame, aPage, dashboard } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

const deadSpace = aGame({
  id: 6,
  title: "Dead Space",
  status: "PLAYING",
  platform: "PS5",
  releaseDate: "2023-01-27",
  playTime: 9,
});
const hades = aGame({ id: 7, title: "Hades", status: "WISHLIST", releaseDate: "2020-09-17" });
const liesOfP = aGame({
  id: 12,
  title: "Lies of P",
  status: "COMPLETED",
  rating: 4.5,
  favorite: true,
  completedAt: "2024-11-12",
});

function mockLibrary(initial: Game[]) {
  let games = [...initial];
  const listRequests: URLSearchParams[] = [];
  const patches: { id: number; body: GameUpdate }[] = [];
  const deletes: number[] = [];

  server.use(
    http.get("*/api/games/dashboard", () => HttpResponse.json(dashboard)),
    http.get("*/api/games", ({ request }) => {
      const params = new URL(request.url).searchParams;
      listRequests.push(params);
      const status = params.get("status");
      const search = (params.get("search") ?? "").toLowerCase();
      const content = games.filter(
        (g) =>
          (!status || status === "ALL" || g.status === status) &&
          g.title.toLowerCase().includes(search),
      );
      return HttpResponse.json(aPage(content));
    }),
    http.patch<{ id: string }, GameUpdate>("*/api/games/:id", async ({ params, request }) => {
      const id = Number(params.id);
      const body = await request.json();
      patches.push({ id, body });
      games = games.map((g) => (g.id === id ? { ...g, ...body } : g));
      return HttpResponse.json(games.find((g) => g.id === id));
    }),
    http.delete<{ id: string }>("*/api/games/:id", ({ params }) => {
      deletes.push(Number(params.id));
      games = games.filter((g) => g.id !== Number(params.id));
      return new HttpResponse(null, { status: 204 });
    }),
  );

  return { listRequests, patches, deletes, lastList: () => listRequests.at(-1) };
}

describe("games library", () => {
  it("shows the status from the URL and switches status and view", async () => {
    const api = mockLibrary([deadSpace, hades, liesOfP]);
    const { router } = renderApp("/games/library?status=COMPLETED");

    expect(await screen.findByRole("heading", { name: "Lies of P" })).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: "Hades" })).not.toBeInTheDocument();
    expect(api.lastList()?.get("status")).toBe("COMPLETED");
    expect(api.lastList()?.get("sortBy")).toBe("UPDATED_AT");
    expect(api.lastList()?.get("sortDirection")).toBe("DESC");

    await userEvent.click(screen.getByRole("button", { name: /^Wishlist/ }));

    expect(await screen.findByRole("heading", { name: "Hades" })).toBeInTheDocument();
    expect(router.state.location.search).toMatchObject({ status: "WISHLIST" });

    await userEvent.click(screen.getByRole("button", { name: "List view" }));

    const table = await screen.findByRole("table");
    expect(within(table).getByRole("link", { name: "Hades" })).toBeInTheDocument();
    expect(router.state.location.search).toMatchObject({ view: "list" });
  });

  it("searches by title", async () => {
    const api = mockLibrary([deadSpace, hades, liesOfP]);
    renderApp("/games/library");

    await screen.findByRole("heading", { name: "Hades" });
    await userEvent.type(screen.getByRole("searchbox", { name: "Search your library" }), "dead");

    expect(await screen.findByText('1 game matches "dead"')).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: "Hades" })).not.toBeInTheDocument();
    expect(api.lastList()?.get("search")).toBe("dead");
  });

  it("sorts by title in ascending order", async () => {
    const api = mockLibrary([deadSpace, hades]);
    renderApp("/games/library");

    await screen.findByRole("heading", { name: "Hades" });
    await userEvent.click(screen.getByRole("combobox", { name: "Sort by" }));
    await userEvent.click(await screen.findByRole("option", { name: "Title" }));

    await waitFor(() => expect(api.lastList()?.get("sortBy")).toBe("TITLE"));
    expect(api.lastList()?.get("sortDirection")).toBe("ASC");
  });

  it("saves every change made in the edit panel", async () => {
    const api = mockLibrary([deadSpace, hades]);
    renderApp("/games/library");

    await userEvent.click(await screen.findByRole("button", { name: "Edit Dead Space" }));
    const panel = await screen.findByRole("dialog", { name: "Dead Space" });

    await userEvent.click(within(panel).getByRole("button", { name: "Completed" }));
    await userEvent.click(within(panel).getByRole("button", { name: "Rate 4.5 of 5" }));
    await userEvent.type(within(panel).getByRole("textbox", { name: "Notes" }), "Great remake");
    await userEvent.tab();

    await waitFor(() =>
      expect(api.patches).toEqual([
        { id: 6, body: { status: "COMPLETED", completedAt: todayIso() } },
        { id: 6, body: { rating: 4.5 } },
        { id: 6, body: { notes: "Great remake" } },
      ]),
    );
    expect(await within(panel).findByText("Saved")).toBeInTheDocument();
    expect(within(panel).getByRole("button", { name: "Completed" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    expect(within(panel).getByText("4.5 of 5")).toBeInTheDocument();
  });

  it("brings a removed game back on undo without deleting it", async () => {
    const api = mockLibrary([deadSpace, hades]);
    renderApp("/games/library");

    await userEvent.click(await screen.findByRole("button", { name: "Edit Hades" }));
    await userEvent.click(await screen.findByRole("button", { name: "Remove" }));

    expect(await screen.findByText("Hades removed")).toBeInTheDocument();
    await waitFor(() =>
      expect(screen.queryByRole("heading", { name: "Hades" })).not.toBeInTheDocument(),
    );

    await userEvent.click(screen.getByRole("button", { name: "Undo" }));

    expect(await screen.findByRole("heading", { name: "Hades" })).toBeInTheDocument();
    expect(api.deletes).toEqual([]);
  });

  it("deletes a removed game once the toast closes", async () => {
    const api = mockLibrary([deadSpace, hades]);
    renderApp("/games/library");

    await userEvent.click(await screen.findByRole("button", { name: "Edit Hades" }));
    await userEvent.click(await screen.findByRole("button", { name: "Remove" }));
    await screen.findByText("Hades removed");

    act(() => {
      toast.dismiss();
    });

    await waitFor(() => expect(api.deletes).toEqual([7]));
    expect(screen.queryByRole("heading", { name: "Hades" })).not.toBeInTheDocument();
  });
});

describe("game details", () => {
  it("shows IGDB details and lets the entry be edited", async () => {
    const api = mockLibrary([deadSpace]);
    server.use(
      http.get("*/api/games/details/:id", () =>
        HttpResponse.json({
          game: deadSpace,
          details: {
            storyline: "Isaac looks for Nicole.",
            summary: "A sci-fi survival horror remake.",
            igdbLastUpdated: "2026-11-20",
            additionalImageUrl: null,
            igdbUrl: "https://www.igdb.com/games/dead-space--1",
            releaseDates: [
              { platform: "PC", releases: [{ date: "2023-01-27", status: "FULL_RELEASE" }] },
            ],
          },
        }),
      ),
    );

    renderApp("/games/library/6");

    expect(
      await screen.findByRole("heading", { name: "Dead Space", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText("A sci-fi survival horror remake.")).toBeInTheDocument();
    const releases = screen.getByRole("table");
    expect(
      within(releases).getByRole("row", { name: "PC 27 Jan 2023 Full release" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "View on IGDB" })).toHaveAttribute(
      "href",
      "https://www.igdb.com/games/dead-space--1",
    );

    const entry = screen.getByRole("complementary", { name: "Your entry" });
    await userEvent.click(within(entry).getByRole("button", { name: "Rate 5 of 5" }));

    await waitFor(() => expect(api.patches).toEqual([{ id: 6, body: { rating: 5 } }]));
    expect(within(entry).getByText("5.0 of 5")).toBeInTheDocument();
  });
});
