import { queryOptions, useMutation, useQueryClient } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { api, ensureOk, unwrap } from "@/api/client";
import type { components } from "@/api/schema";

export type CurrentUser = components["schemas"]["CurrentUserResponse"];
export type Credentials = components["schemas"]["LoginRequest"];
export type PasswordChange = components["schemas"]["ChangePasswordRequest"];

export function useChangePassword() {
  return useMutation({
    mutationFn: (passwords: PasswordChange) =>
      ensureOk(api.PUT("/api/auth/password", { body: passwords })),
  });
}

export const currentUserQuery = queryOptions({
  queryKey: ["current-user"],
  queryFn: async (): Promise<CurrentUser | null> => {
    const { data, response } = await api.GET("/api/auth/me");
    if (response.status === 401) {
      return null;
    }
    if (data === undefined) {
      throw new Error(`Request failed with status ${response.status}`);
    }
    return data;
  },
  staleTime: Number.POSITIVE_INFINITY,
});

export function useLogin() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (credentials: Credentials) =>
      unwrap(api.POST("/api/auth/login", { body: credentials })),
    onSuccess: (user) => queryClient.setQueryData(currentUserQuery.queryKey, user),
  });
}

export function useLogout() {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  return useMutation({
    mutationFn: () => ensureOk(api.POST("/api/auth/logout")),
    onSuccess: async () => {
      queryClient.setQueryData(currentUserQuery.queryKey, null);
      await navigate({ to: "/login" });
      queryClient.removeQueries({
        predicate: (query) => query.queryKey[0] !== currentUserQuery.queryKey[0],
      });
    },
  });
}
