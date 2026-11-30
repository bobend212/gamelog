import { queryOptions, useMutation, useQueryClient } from "@tanstack/react-query";
import { api, ensureOk, unwrap } from "@/api/client";
import type { components } from "@/api/schema";

export type AdminUser = components["schemas"]["AdminUserResponse"];
export type NewUser = components["schemas"]["CreateUserRequest"];
export type Role = AdminUser["role"];

const usersKey = ["admin-users"];

export const usersQuery = queryOptions({
  queryKey: usersKey,
  queryFn: () => unwrap(api.GET("/api/admin/users")),
});

function useUsersMutation<T>(mutationFn: (variables: T) => Promise<void>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => queryClient.invalidateQueries({ queryKey: usersKey }),
  });
}

export function useCreateUser() {
  return useUsersMutation((user: NewUser) =>
    ensureOk(api.POST("/api/admin/users", { body: user })),
  );
}

export function useUpdateAccess() {
  return useUsersMutation(({ id, role, enabled }: { id: number; role: Role; enabled: boolean }) =>
    ensureOk(
      api.PUT("/api/admin/users/{id}", { params: { path: { id } }, body: { role, enabled } }),
    ),
  );
}

export function useSetPassword() {
  return useUsersMutation(({ id, password }: { id: number; password: string }) =>
    ensureOk(
      api.PUT("/api/admin/users/{id}/password", { params: { path: { id } }, body: { password } }),
    ),
  );
}

export function useDeleteUser() {
  return useUsersMutation((id: number) =>
    ensureOk(api.DELETE("/api/admin/users/{id}", { params: { path: { id } } })),
  );
}
