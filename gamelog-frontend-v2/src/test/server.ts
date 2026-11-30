import { HttpResponse, http } from "msw";
import { setupServer } from "msw/node";
import { currentUser } from "./fixtures";

export const server = setupServer(http.get("*/api/auth/me", () => HttpResponse.json(currentUser)));
