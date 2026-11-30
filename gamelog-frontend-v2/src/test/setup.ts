import "@testing-library/jest-dom/vitest";
import { act, cleanup } from "@testing-library/react";
import { toast } from "sonner";
import { afterAll, afterEach } from "vitest";
import { server } from "./server";

window.scrollTo = () => {};
Element.prototype.hasPointerCapture = () => false;
Element.prototype.setPointerCapture = () => {};
Element.prototype.releasePointerCapture = () => {};
Element.prototype.scrollIntoView = () => {};

server.listen({ onUnhandledFrame: "error" });

afterEach(() => {
  act(() => {
    toast.dismiss();
  });
  cleanup();
  localStorage.clear();
  server.resetHandlers();
});

afterAll(() => server.close());
