import { useQuery } from "@tanstack/react-query";
import { type FormEvent, useState } from "react";
import { toast } from "sonner";
import { Page, PageHeader } from "@/components/layout/page";
import { Panel } from "@/components/panel";
import { TextField } from "@/components/text-field";
import { Button } from "@/components/ui/button";
import { passwordProblem } from "@/lib/password";
import { currentUserQuery, useChangePassword } from "./queries";

export function AccountPage() {
  const { data: user } = useQuery(currentUserQuery);

  return (
    <Page>
      <PageHeader eyebrow="Account" title={user?.username ?? "Account"} />
      <Panel
        title="Password"
        description="Changing it logs you out on your other devices. This one stays logged in."
      >
        <ChangePasswordForm />
      </Panel>
    </Page>
  );
}

function ChangePasswordForm() {
  const changePassword = useChangePassword();
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [repeatedPassword, setRepeatedPassword] = useState("");
  const [touched, setTouched] = useState(false);

  const currentProblem = currentPassword === "" ? "Enter your current password." : null;
  const newProblem = passwordProblem(newPassword);
  const repeatProblem = repeatedPassword === newPassword ? null : "The passwords do not match.";

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setTouched(true);
    if (currentProblem || newProblem || repeatProblem) return;
    changePassword.mutate(
      { currentPassword, newPassword },
      {
        onSuccess: () => {
          toast.success("Password changed");
          setCurrentPassword("");
          setNewPassword("");
          setRepeatedPassword("");
          setTouched(false);
        },
      },
    );
  };

  return (
    <form onSubmit={submit} noValidate className="flex max-w-md flex-col gap-4 pt-2">
      <TextField
        label="Current password"
        type="password"
        autoComplete="current-password"
        error={touched ? currentProblem : null}
        value={currentPassword}
        onChange={(event) => setCurrentPassword(event.target.value)}
      />
      <TextField
        label="New password"
        type="password"
        autoComplete="new-password"
        error={touched ? newProblem : null}
        value={newPassword}
        onChange={(event) => setNewPassword(event.target.value)}
      />
      <TextField
        label="Repeat new password"
        type="password"
        autoComplete="new-password"
        error={touched ? repeatProblem : null}
        value={repeatedPassword}
        onChange={(event) => setRepeatedPassword(event.target.value)}
      />
      {changePassword.isError && (
        <p role="alert" className="text-sm text-destructive">
          {changePassword.error.message}
        </p>
      )}
      <div>
        <Button type="submit" size="lg" disabled={changePassword.isPending}>
          {changePassword.isPending ? "Changing..." : "Change password"}
        </Button>
      </div>
    </form>
  );
}
