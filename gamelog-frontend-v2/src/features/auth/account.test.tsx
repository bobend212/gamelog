import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import { currentUser } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

function mockPasswordChange({ wrongCurrent = false } = {}) {
  const bodies: unknown[] = [];
  server.use(
    http.put("*/api/auth/password", async ({ request }) => {
      bodies.push(await request.json());
      return wrongCurrent
        ? HttpResponse.json({ detail: "Your current password is wrong." }, { status: 400 })
        : new HttpResponse(null, { status: 204 });
    }),
  );
  return { bodies };
}

async function fillPasswords(current: string, next: string, repeated: string) {
  const form = await screen.findByRole("region", { name: "Password" });
  if (current) await userEvent.type(within(form).getByLabelText("Current password"), current);
  if (next) await userEvent.type(within(form).getByLabelText("New password"), next);
  if (repeated) await userEvent.type(within(form).getByLabelText("Repeat new password"), repeated);
  await userEvent.click(within(form).getByRole("button", { name: "Change password" }));
  return form;
}

describe("account", () => {
  it("opens from the user in the sidebar", async () => {
    server.use(http.get("*/api/vod-providers", () => HttpResponse.json([])));
    renderApp("/services");

    await userEvent.click(
      within(await screen.findByRole("complementary")).getByRole("link", {
        name: currentUser.username,
      }),
    );

    expect(await screen.findByRole("heading", { name: currentUser.username })).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Password" })).toBeInTheDocument();
  });

  it("checks the passwords before sending them", async () => {
    const api = mockPasswordChange();
    renderApp("/account");

    const form = await fillPasswords("", "short", "other");

    expect(within(form).getByText("Enter your current password.")).toBeInTheDocument();
    expect(within(form).getByText("Use at least 8 characters.")).toBeInTheDocument();
    expect(within(form).getByText("The passwords do not match.")).toBeInTheDocument();
    expect(api.bodies).toEqual([]);
  });

  it("changes the password and clears the form", async () => {
    const api = mockPasswordChange();
    renderApp("/account");

    const form = await fillPasswords("old-password", "new-password", "new-password");

    expect(await screen.findByText("Password changed")).toBeInTheDocument();
    expect(api.bodies).toEqual([{ currentPassword: "old-password", newPassword: "new-password" }]);
    expect(within(form).getByLabelText("Current password")).toHaveValue("");
    expect(within(form).getByLabelText("New password")).toHaveValue("");
  });

  it("says so when the current password is wrong", async () => {
    mockPasswordChange({ wrongCurrent: true });
    renderApp("/account");

    const form = await fillPasswords("wrong-password", "new-password", "new-password");

    expect(await within(form).findByRole("alert")).toHaveTextContent(
      "Your current password is wrong.",
    );
  });
});
