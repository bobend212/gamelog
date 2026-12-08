import createClient from "openapi-fetch";
import type { paths } from "./schema";

export const api = createClient<paths>({ baseUrl: window.location.origin });

const SAFE_METHODS = ["GET", "HEAD", "OPTIONS"];

function csrfToken() {
  const cookie = document.cookie.split("; ").find((entry) => entry.startsWith("XSRF-TOKEN="));
  return cookie ? decodeURIComponent(cookie.slice("XSRF-TOKEN=".length)) : undefined;
}

api.use({
  onRequest({ request }) {
    const token = csrfToken();
    if (token && !SAFE_METHODS.includes(request.method)) {
      request.headers.set("X-XSRF-TOKEN", token);
    }
    return request;
  },
  onResponse({ request, response }) {
    const isAuthRequest = new URL(request.url).pathname.startsWith("/api/auth/");
    if (response.status === 401 && !isAuthRequest) {
      const current = window.location.pathname + window.location.search;
      window.location.assign(`/login?redirect=${encodeURIComponent(current)}`);
    }
    return response;
  },
});

type ApiResult<T> = { data?: T; error?: unknown; response: Response };

function failure(error: unknown, response: Response) {
  const detail = (error as { detail?: string } | undefined)?.detail;
  return new Error(detail ?? `Request failed with status ${response.status}`);
}

export async function unwrap<T>(request: Promise<ApiResult<T>>): Promise<T> {
  const { data, error, response } = await request;
  if (data === undefined) {
    throw failure(error, response);
  }
  return data;
}

export async function ensureOk(request: Promise<ApiResult<unknown>>): Promise<void> {
  const { error, response } = await request;
  if (!response.ok) {
    throw failure(error, response);
  }
}
