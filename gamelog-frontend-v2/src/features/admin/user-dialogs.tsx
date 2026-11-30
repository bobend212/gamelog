import { KeyRound, Trash2, UserPlus } from "lucide-react";
import { type ComponentProps, type FormEvent, useId, useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { type AdminUser, type Role, useCreateUser, useDeleteUser, useSetPassword } from "./queries";

const labelClass = "flex flex-col gap-2 text-[13px] font-semibold text-muted-foreground";
const USERNAME = /^[A-Za-z0-9._-]{3,50}$/;
const MIN_PASSWORD = 8;
const MAX_PASSWORD = 72;

export const roleLabels: Record<Role, string> = { USER: "User", ADMIN: "Admin" };

function plural(count: number, one: string, many: string) {
  return `${count} ${count === 1 ? one : many}`;
}

function libraryCounts(user: AdminUser) {
  return `${plural(user.games, "game", "games")}, ${plural(user.tvShows, "TV show", "TV shows")} and ${plural(user.movies, "movie", "movies")}`;
}

function passwordProblem(password: string) {
  if (password.length < MIN_PASSWORD) return `Use at least ${MIN_PASSWORD} characters.`;
  if (password.length > MAX_PASSWORD) return `Use at most ${MAX_PASSWORD} characters.`;
  return null;
}

function TextField({
  label,
  error,
  ...inputProps
}: { label: string; error: string | null } & ComponentProps<typeof Input>) {
  const errorId = useId();
  return (
    <div className="flex flex-col gap-2">
      <label className={labelClass}>
        {label}
        <Input
          className="h-10 text-foreground"
          aria-invalid={error !== null}
          aria-describedby={error ? errorId : undefined}
          {...inputProps}
        />
      </label>
      {error && (
        <span id={errorId} className="text-xs font-medium text-destructive">
          {error}
        </span>
      )}
    </div>
  );
}

export function AddUserDialog() {
  const createUser = useCreateUser();
  const [open, setOpen] = useState(false);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState<Role>("USER");
  const [touched, setTouched] = useState(false);

  const usernameProblem = USERNAME.test(username)
    ? null
    : "Use 3 to 50 letters, digits, dots, dashes or underscores.";
  const passwordIssue = passwordProblem(password);

  const reset = () => {
    setUsername("");
    setPassword("");
    setRole("USER");
    setTouched(false);
    createUser.reset();
  };

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setTouched(true);
    if (usernameProblem || passwordIssue) return;
    createUser.mutate(
      { username, password, role },
      {
        onSuccess: () => {
          toast.success(`Account ${username} created`);
          setOpen(false);
          reset();
        },
      },
    );
  };

  return (
    <Dialog
      open={open}
      onOpenChange={(next) => {
        setOpen(next);
        if (!next) reset();
      }}
    >
      <DialogTrigger asChild>
        <Button size="lg">
          <UserPlus aria-hidden />
          Add user
        </Button>
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Add user</DialogTitle>
          <DialogDescription>
            Give the username and password to the person. They start with an empty library.
          </DialogDescription>
        </DialogHeader>
        <form onSubmit={submit} noValidate className="flex flex-col gap-4">
          <TextField
            label="Username"
            autoComplete="off"
            autoCapitalize="none"
            spellCheck={false}
            error={touched ? usernameProblem : null}
            value={username}
            onChange={(event) => setUsername(event.target.value)}
          />
          <TextField
            label="Password"
            type="password"
            autoComplete="new-password"
            error={touched ? passwordIssue : null}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
          <div className={labelClass}>
            Role
            <Select value={role} onValueChange={(value) => setRole(value as Role)}>
              <SelectTrigger aria-label="Role" className="h-10 w-full text-foreground">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="USER">{roleLabels.USER}</SelectItem>
                <SelectItem value="ADMIN">{roleLabels.ADMIN}</SelectItem>
              </SelectContent>
            </Select>
          </div>
          {createUser.isError && (
            <p role="alert" className="text-sm text-destructive">
              {createUser.error.message}
            </p>
          )}
          <DialogFooter>
            <Button type="submit" size="lg" disabled={createUser.isPending}>
              {createUser.isPending ? "Creating..." : "Create account"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export function SetPasswordDialog({ user }: { user: AdminUser }) {
  const setPassword = useSetPassword();
  const [open, setOpen] = useState(false);
  const [password, setPasswordValue] = useState("");
  const [touched, setTouched] = useState(false);
  const issue = passwordProblem(password);

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setTouched(true);
    if (issue) return;
    setPassword.mutate(
      { id: user.id, password },
      {
        onSuccess: () => {
          toast.success(`New password set for ${user.username}`);
          setOpen(false);
        },
      },
    );
  };

  return (
    <Dialog
      open={open}
      onOpenChange={(next) => {
        setOpen(next);
        setPasswordValue("");
        setTouched(false);
        setPassword.reset();
      }}
    >
      <DialogTrigger asChild>
        <Button variant="outline">
          <KeyRound aria-hidden />
          Set password
        </Button>
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>New password for {user.username}</DialogTitle>
          <DialogDescription>
            They are logged out everywhere and log in again with the new password.
          </DialogDescription>
        </DialogHeader>
        <form onSubmit={submit} noValidate className="flex flex-col gap-4">
          <TextField
            label="New password"
            type="password"
            autoComplete="new-password"
            error={touched ? issue : null}
            value={password}
            onChange={(event) => setPasswordValue(event.target.value)}
          />
          {setPassword.isError && (
            <p role="alert" className="text-sm text-destructive">
              {setPassword.error.message}
            </p>
          )}
          <DialogFooter>
            <Button type="submit" size="lg" disabled={setPassword.isPending}>
              Set password
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export function DeleteUserDialog({ user }: { user: AdminUser }) {
  const deleteUser = useDeleteUser();
  const [open, setOpen] = useState(false);

  return (
    <Dialog
      open={open}
      onOpenChange={(next) => {
        setOpen(next);
        deleteUser.reset();
      }}
    >
      <DialogTrigger asChild>
        <Button variant="ghost" className="text-destructive">
          <Trash2 aria-hidden />
          Delete
        </Button>
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Delete {user.username}?</DialogTitle>
          <DialogDescription>
            This removes the account and its whole library: {libraryCounts(user)}. It cannot be
            undone.
          </DialogDescription>
        </DialogHeader>
        {deleteUser.isError && (
          <p role="alert" className="text-sm text-destructive">
            {deleteUser.error.message}
          </p>
        )}
        <DialogFooter>
          <DialogClose asChild>
            <Button variant="outline" size="lg">
              Cancel
            </Button>
          </DialogClose>
          <Button
            variant="destructive"
            size="lg"
            disabled={deleteUser.isPending}
            onClick={() =>
              deleteUser.mutate(user.id, {
                onSuccess: () => {
                  toast.success(`Account ${user.username} deleted`);
                  setOpen(false);
                },
              })
            }
          >
            Delete account
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
