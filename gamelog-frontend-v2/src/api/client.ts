import createClient from "openapi-fetch";
import type { paths } from "./schema";

export const api = createClient<paths>({ baseUrl: window.location.origin });

type ApiResult<T> = { data?: T; error?: unknown; response: Response };

export async function unwrap<T>(request: Promise<ApiResult<T>>): Promise<T> {
  const { data, error, response } = await request;
  if (data === undefined) {
    const detail = (error as { detail?: string } | undefined)?.detail;
    throw new Error(detail ?? `Request failed with status ${response.status}`);
  }
  return data;
}
