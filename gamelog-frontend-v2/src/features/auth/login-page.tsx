import { useNavigate } from "@tanstack/react-router";
import { LibraryBig } from "lucide-react";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useLogin } from "./queries";

const labelClass = "flex flex-col gap-2 text-[13px] font-semibold text-muted-foreground";

export function LoginPage({ redirectTo }: { redirectTo: string }) {
  const navigate = useNavigate();
  const login = useLogin();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    login.mutate({ username, password }, { onSuccess: () => navigate({ href: redirectTo }) });
  };

  return (
    <main className="flex min-h-dvh items-center justify-center px-4 py-10">
      <div className="flex w-full max-w-sm flex-col gap-7">
        <div className="flex flex-col items-center gap-3 text-center">
          <span className="flex size-11 items-center justify-center rounded-xl bg-primary text-primary-foreground">
            <LibraryBig className="size-6" aria-hidden />
          </span>
          <div>
            <h1 className="text-2xl font-semibold tracking-tight">The Library</h1>
            <p className="mt-1 text-sm text-muted-foreground">Log in to your account</p>
          </div>
        </div>
        <form onSubmit={submit} className="flex flex-col gap-4 rounded-xl border bg-card p-5">
          <label className={labelClass}>
            Username
            <Input
              name="username"
              autoComplete="username"
              autoCapitalize="none"
              autoCorrect="off"
              spellCheck={false}
              required
              className="h-10 text-foreground"
              aria-invalid={login.isError}
              value={username}
              onChange={(event) => setUsername(event.target.value)}
            />
          </label>
          <label className={labelClass}>
            Password
            <Input
              name="password"
              type="password"
              autoComplete="current-password"
              required
              className="h-10 text-foreground"
              aria-invalid={login.isError}
              value={password}
              onChange={(event) => setPassword(event.target.value)}
            />
          </label>
          {login.isError && (
            <p role="alert" className="text-sm text-destructive">
              {login.error.message}
            </p>
          )}
          <Button type="submit" size="lg" className="mt-1 h-10" disabled={login.isPending}>
            {login.isPending ? "Logging in..." : "Log in"}
          </Button>
        </form>
      </div>
    </main>
  );
}
