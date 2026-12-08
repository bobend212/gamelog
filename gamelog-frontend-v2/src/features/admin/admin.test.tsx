import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { components } from "@/api/schema";
import type { AdminUser } from "@/features/admin/queries";
import { currentUser } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

const owner: AdminUser = {
  id: currentUser.id,
  username: currentUser.username,
  role: "ADMIN",
  enabled: true,
  createdAt: "2026-11-30T10:00:00Z",
  lastLoginAt: "2026-11-30T12:00:00Z",
  games: 336,
  movies: 224,
  tvShows: 159,
};

const family: AdminUser = {
  id: 2,
  username: "family",
  role: "USER",
  enabled: true,
  createdAt: "2026-12-01T09:00:00Z",
  lastLoginAt: null,
  games: 1,
  movies: 0,
  tvShows: 3,
};

const syncResponse: components["schemas"]["SyncResponse"] = {
  itemsProcessed: 41,
  itemsUpdated: 1,
  fieldChanges: [
    { title: "Crowsworn", fieldName: "releaseDate", oldValue: null, newValue: "2027-03-18" },
  ],
};

type Call = { method: string; path: string; body?: unknown };

function mockAdmin({ createStatus = 201 } = {}) {
  const calls: Call[] = [];
  const record = async (request: Request) => {
    const url = new URL(request.url);
    const text = request.method === "GET" ? "" : await request.text();
    calls.push({
      method: request.method,
      path: url.pathname + url.search,
      ...(text ? { body: JSON.parse(text) } : {}),
    });
  };
  server.use(
    http.get("*/api/admin/users", () => HttpResponse.json([family, owner])),
    http.post("*/api/admin/users", async ({ request }) => {
      await record(request);
      return createStatus === 201
        ? new HttpResponse(null, { status: 201 })
        : HttpResponse.json({ detail: "User 'family' already exists." }, { status: createStatus });
    }),
    http.put("*/api/admin/users/:id", async ({ request }) => {
      await record(request);
      return new HttpResponse(null, { status: 204 });
    }),
    http.put("*/api/admin/users/:id/password", async ({ request }) => {
      await record(request);
      return new HttpResponse(null, { status: 204 });
    }),
    http.delete("*/api/admin/users/:id", async ({ request }) => {
      await record(request);
      return new HttpResponse(null, { status: 204 });
    }),
    http.patch("*/api/sync/*", async ({ request }) => {
      await record(request);
      return HttpResponse.json(syncResponse);
    }),
  );
  return { calls };
}

async function userCard(username: string) {
  return screen.findByRole("listitem", { name: username });
}

describe("admin users", () => {
  it("lists every user with their library and does not offer actions on yourself", async () => {
    mockAdmin();
    renderApp("/admin");

    const familyCard = await userCard("family");
    expect(within(familyCard).getByText("User", { selector: "p" })).toBeInTheDocument();
    expect(within(familyCard).getByText("never logged in", { exact: false })).toBeInTheDocument();
    expect(
      within(familyCard).getByRole("combobox", { name: "Role of family" }),
    ).toBeInTheDocument();

    const ownerCard = await userCard("owner");
    expect(within(ownerCard).getByText("You")).toBeInTheDocument();
    expect(within(ownerCard).getByText("336")).toBeInTheDocument();
    expect(within(ownerCard).queryByRole("button", { name: "Block" })).not.toBeInTheDocument();
    expect(screen.getAllByRole("link", { name: "Admin" }).length).toBeGreaterThan(0);
  });

  it("creates a user after checking the username and password", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    await userEvent.click(await screen.findByRole("button", { name: "Add user" }));
    const dialog = await screen.findByRole("dialog", { name: "Add user" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Create account" }));
    expect(
      within(dialog).getByText("Use 3 to 50 letters, digits, dots, dashes or underscores."),
    ).toBeInTheDocument();
    expect(within(dialog).getByText("Use at least 8 characters.")).toBeInTheDocument();
    expect(api.calls).toEqual([]);

    await userEvent.type(within(dialog).getByLabelText("Username"), "newbie");
    await userEvent.type(within(dialog).getByLabelText("Password"), "newbie-password");
    await userEvent.click(within(dialog).getByRole("combobox", { name: "Role" }));
    await userEvent.click(await screen.findByRole("option", { name: "Admin" }));
    await userEvent.click(within(dialog).getByRole("button", { name: "Create account" }));

    expect(await screen.findByText("Account newbie created")).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(api.calls).toEqual([
      {
        method: "POST",
        path: "/api/admin/users",
        body: { username: "newbie", password: "newbie-password", role: "ADMIN" },
      },
    ]);
  });

  it("shows why the server refused a new user", async () => {
    mockAdmin({ createStatus: 409 });
    renderApp("/admin");

    await userEvent.click(await screen.findByRole("button", { name: "Add user" }));
    const dialog = await screen.findByRole("dialog", { name: "Add user" });
    await userEvent.type(within(dialog).getByLabelText("Username"), "family");
    await userEvent.type(within(dialog).getByLabelText("Password"), "family-password");
    await userEvent.click(within(dialog).getByRole("button", { name: "Create account" }));

    expect(await within(dialog).findByRole("alert")).toHaveTextContent(
      "User 'family' already exists.",
    );
  });

  it("blocks a user and changes their role", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    const card = await userCard("family");
    await userEvent.click(within(card).getByRole("button", { name: "Block" }));
    expect(await screen.findByText("family is blocked")).toBeInTheDocument();

    await userEvent.click(within(card).getByRole("combobox", { name: "Role of family" }));
    await userEvent.click(await screen.findByRole("option", { name: "Admin" }));
    expect(await screen.findByText("family is now admin")).toBeInTheDocument();

    expect(api.calls).toEqual([
      { method: "PUT", path: "/api/admin/users/2", body: { role: "USER", enabled: false } },
      { method: "PUT", path: "/api/admin/users/2", body: { role: "ADMIN", enabled: true } },
    ]);
  });

  it("sets a new password for a user", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    await userEvent.click(
      within(await userCard("family")).getByRole("button", { name: "Set password" }),
    );
    const dialog = await screen.findByRole("dialog", { name: "New password for family" });
    await userEvent.type(within(dialog).getByLabelText("New password"), "another-password");
    await userEvent.click(within(dialog).getByRole("button", { name: "Set password" }));

    expect(await screen.findByText("New password set for family")).toBeInTheDocument();
    expect(api.calls).toEqual([
      {
        method: "PUT",
        path: "/api/admin/users/2/password",
        body: { password: "another-password" },
      },
    ]);
  });

  it("deletes a user with their library only after confirming", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    await userEvent.click(within(await userCard("family")).getByRole("button", { name: "Delete" }));
    const dialog = await screen.findByRole("dialog", { name: "Delete family?" });
    expect(dialog).toHaveTextContent("1 game, 3 TV shows and 0 movies");
    expect(api.calls).toEqual([]);
    await userEvent.click(within(dialog).getByRole("button", { name: "Delete account" }));

    expect(await screen.findByText("Account family deleted")).toBeInTheDocument();
    expect(api.calls).toEqual([{ method: "DELETE", path: "/api/admin/users/2" }]);
  });

  it("keeps a regular user out of the admin panel", async () => {
    server.use(
      http.get("*/api/auth/me", () => HttpResponse.json({ ...currentUser, role: "USER" })),
      http.get("*/api/games/dashboard", () =>
        HttpResponse.json({ detail: "skip" }, { status: 500 }),
      ),
      http.get("*/api/games", () => HttpResponse.json({ detail: "skip" }, { status: 500 })),
    );
    const { router } = renderApp("/admin");

    await waitFor(() => expect(router.state.location.pathname).toBe("/games"));
    expect(screen.queryByRole("link", { name: "Admin" })).not.toBeInTheDocument();
  });
});

describe("admin sync", () => {
  it("syncs playing and wishlist games with IGDB by default and lists the changes", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    await userEvent.click(await screen.findByRole("button", { name: "Sync games" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with IGDB" });
    await userEvent.click(
      within(dialog).getByRole("button", { name: "Sync playing and wishlist" }),
    );

    expect(await within(dialog).findByText("Checked 41 games, 1 updated.")).toBeInTheDocument();
    expect(within(dialog).getByText("releaseDate: empty → 2027-03-18")).toBeInTheDocument();
    expect(api.calls).toEqual([
      { method: "PATCH", path: "/api/sync/games?status=PLAYING&status=WISHLIST" },
    ]);
  });

  it("offers all games second and syncs a single status when one is picked", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    await userEvent.click(await screen.findByRole("button", { name: "Sync games" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with IGDB" });
    await userEvent.click(within(dialog).getByRole("combobox", { name: "Games to sync" }));
    const options = (await screen.findAllByRole("option")).map((o) => o.textContent);
    expect(options.slice(0, 2)).toEqual(["Playing and wishlist", "All games"]);
    await userEvent.click(screen.getByRole("option", { name: "Wishlist" }));
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync wishlist" }));

    await within(dialog).findByText("Checked 41 games, 1 updated.");
    expect(api.calls).toEqual([{ method: "PATCH", path: "/api/sync/games?status=WISHLIST" }]);
  });

  it("syncs all TV shows or a single status with TMDB", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    await userEvent.click(await screen.findByRole("button", { name: "Sync TV shows" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with TMDB" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync all TV shows" }));
    await within(dialog).findByText("Checked 41 TV shows, 1 updated.");

    await userEvent.click(within(dialog).getByRole("combobox", { name: "TV shows to sync" }));
    await userEvent.click(await screen.findByRole("option", { name: "Up to date" }));
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync up to date" }));

    await waitFor(() =>
      expect(api.calls).toEqual([
        { method: "PATCH", path: "/api/sync/tv-shows/all" },
        { method: "PATCH", path: "/api/sync/tv-shows?trackingType=UP_TO_DATE" },
      ]),
    );
  });

  it("syncs all movies from TMDB without a scope to pick", async () => {
    const api = mockAdmin();
    renderApp("/admin");

    await userEvent.click(await screen.findByRole("button", { name: "Sync movies" }));
    const dialog = await screen.findByRole("dialog", { name: "Sync with TMDB" });
    expect(within(dialog).queryByRole("combobox")).not.toBeInTheDocument();
    await userEvent.click(within(dialog).getByRole("button", { name: "Sync all movies" }));

    expect(await within(dialog).findByText("Checked 41 movies, 1 updated.")).toBeInTheDocument();
    expect(api.calls).toEqual([{ method: "PATCH", path: "/api/sync/movies" }]);
  });
});
