import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HttpResponse, http } from "msw";
import { describe, expect, it } from "vitest";
import type { StreamingService } from "@/features/services/queries";
import { appleTvAmazonChannel, disneyPlus, hboMax, netflix } from "@/test/fixtures";
import { renderApp } from "@/test/render-app";
import { server } from "@/test/server";

const services: StreamingService[] = [
  { ...appleTvAmazonChannel, subscribed: false },
  { ...disneyPlus, subscribed: false },
  { ...hboMax, subscribed: false },
  { ...netflix, subscribed: true },
  { id: 2363, name: "Polsat Box Go", logoPath: "/polsat.png", subscribed: false },
];

function mockServices({ failPatch = false } = {}) {
  let current = services.map((service) => ({ ...service }));
  const patches: string[] = [];
  server.use(
    http.get("*/api/vod-providers", () => HttpResponse.json(current)),
    http.patch<{ id: string }>("*/api/vod-providers/:id", ({ params, request }) => {
      const subscribed = new URL(request.url).searchParams.get("subscribed");
      patches.push(`${params.id} ${subscribed}`);
      if (failPatch) {
        return new HttpResponse(null, { status: 500 });
      }
      current = current.map((service) =>
        service.id === Number(params.id)
          ? { ...service, subscribed: subscribed === "true" }
          : service,
      );
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return { patches };
}

describe("my services", () => {
  it("lists the main services first and saves a subscription", async () => {
    const api = mockServices();
    renderApp("/services");

    expect(await screen.findByRole("heading", { name: "My services" })).toBeInTheDocument();
    const main = await screen.findByRole("region", { name: "Main services" });
    expect(
      within(main)
        .getAllByRole("listitem")
        .map((item) => item.textContent),
    ).toEqual(["Disney Plus", "Netflix", "HBO Max"]);
    const more = screen.getByRole("region", { name: "More services" });
    expect(
      within(more)
        .getAllByRole("listitem")
        .map((item) => item.textContent),
    ).toEqual(["Apple TV Amazon Channel", "Polsat Box Go"]);
    expect(screen.getByRole("switch", { name: "Netflix" })).toBeChecked();
    expect(screen.getAllByRole("link", { name: "Services" })[0]).toHaveAttribute(
      "href",
      "/services",
    );

    await userEvent.click(screen.getByRole("switch", { name: "HBO Max" }));

    expect(screen.getByRole("switch", { name: "HBO Max" })).toBeChecked();
    await waitFor(() => expect(api.patches).toEqual(["1899 true"]));
  });

  it("turns a service back off when saving fails", async () => {
    mockServices({ failPatch: true });
    renderApp("/services");

    await userEvent.click(await screen.findByRole("switch", { name: "HBO Max" }));

    expect(await screen.findByText("Could not save the change. Try again.")).toBeInTheDocument();
    expect(screen.getByRole("switch", { name: "HBO Max" })).not.toBeChecked();
  });
});
