import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { afterEach, describe, expect, it } from "vitest";
import { currentUser } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

type LoginCall = { body: unknown; csrf: string | null };

function mockLoggedOut({ password = "secret" } = {}) {
  const logins: LoginCall[] = [];
  server.use(
    http.get("*/api/auth/me", () => new HttpResponse(null, { status: 401 })),
    http.post("*/api/auth/login", async ({ request }) => {
      const body = (await request.json()) as { username: string; password: string };
      logins.push({ body, csrf: request.headers.get("X-XSRF-TOKEN") });
      if (body.password !== password) {
        return HttpResponse.json(
          { status: 401, detail: "Invalid username or password." },
          { status: 401 },
        );
      }
      return HttpResponse.json(currentUser);
    }),
    http.get("*/api/vod-providers", () => HttpResponse.json([])),
  );
  return { logins };
}

async function logIn(password: string) {
  const user = userEvent.setup();
  await user.type(await screen.findByLabelText("Username"), "owner");
  await user.type(screen.getByLabelText("Password"), password);
  await user.click(screen.getByRole("button", { name: "Log in" }));
}

afterEach(() => {
  document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT";
});

describe("login", () => {
  it("sends a logged out visitor to the login page and back after logging in", async () => {
    document.cookie = "XSRF-TOKEN=test-token";
    const api = mockLoggedOut();
    const { router } = renderApp("/services");

    expect(await screen.findByRole("heading", { name: "The Library" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/login");
    expect(router.state.location.search).toEqual({ redirect: "/services" });
    expect(screen.queryByRole("navigation", { name: "Main" })).not.toBeInTheDocument();

    await logIn("secret");

    expect(await screen.findByRole("heading", { name: "My services" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/services");
    expect(screen.getByText(currentUser.username)).toBeInTheDocument();
    expect(api.logins).toEqual([
      { body: { username: "owner", password: "secret" }, csrf: "test-token" },
    ]);
  });

  it("shows an error for a wrong password and stays on the login page", async () => {
    mockLoggedOut();
    const { router } = renderApp("/services");

    await logIn("wrong");

    expect(await screen.findByRole("alert")).toHaveTextContent("Invalid username or password.");
    expect(router.state.location.pathname).toBe("/login");
    expect(screen.getByLabelText("Password")).toHaveAttribute("aria-invalid", "true");
  });

  it("sends a logged in user from the login page to the redirect target", async () => {
    server.use(http.get("*/api/vod-providers", () => HttpResponse.json([])));
    const { router } = renderApp("/login?redirect=%2Fservices");

    expect(await screen.findByRole("heading", { name: "My services" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/services");
  });
});

describe("logout", () => {
  it("ends the session and returns to the login page", async () => {
    document.cookie = "XSRF-TOKEN=test-token";
    const logouts: (string | null)[] = [];
    server.use(
      http.get("*/api/vod-providers", () => HttpResponse.json([])),
      http.post("*/api/auth/logout", ({ request }) => {
        logouts.push(request.headers.get("X-XSRF-TOKEN"));
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const { router } = renderApp("/services");
    expect(await screen.findByRole("heading", { name: "My services" })).toBeInTheDocument();

    await userEvent.click(
      within(screen.getByRole("complementary")).getByRole("button", { name: "Log out" }),
    );

    expect(await screen.findByRole("button", { name: "Log in" })).toBeInTheDocument();
    await waitFor(() => expect(router.state.location.pathname).toBe("/login"));
    expect(logouts).toEqual(["test-token"]);
    expect(screen.queryByText(currentUser.username)).not.toBeInTheDocument();
  });
});
