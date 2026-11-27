import createClient from "openapi-fetch";
import type { paths } from "./schema";

export const api = createClient<paths>({ baseUrl: window.location.origin });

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
