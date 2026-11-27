# gamelog-frontend-v2

New frontend for The Library. Claude builds and maintains it; the owner manages features and reviews the running app, not the code. The old `../gamelog-frontend` (CRA) stays untouched as backup and reference until phase 5.

## Stack

- React 19, Vite 8, TypeScript 5.9 strict (stays on 5.x until openapi-typescript supports newer TypeScript)
- Tailwind CSS 4 and shadcn/ui (`radix-nova` style, components in `src/components/ui`, add with `npx shadcn add <name>`)
- TanStack Router (file routes in `src/routes`, tree generated into `src/routeTree.gen.ts`, commit it) and TanStack Query
- openapi-fetch with types generated from the backend OpenAPI into `src/api/schema.d.ts`
- Vitest, Testing Library, MSW; Biome for lint and format
- Docker: nginx serves `dist` and proxies `/api` to `backend:8080`, so there is no CORS and no API URL baked into the build

## Commands

```bash
npm run dev          # http://localhost:5173, proxies /api to localhost:8080
npm run api:gen      # regenerate src/api/schema.d.ts, backend must run on :8080
npm run check        # biome lint + format (npm run format fixes)
npm run typecheck
npm test
npm run build
```

Backend and v2 container, from `../gamelog` (the env file holds the secrets, never print it):

```bash
docker compose --env-file src/main/resources/.env up -d --build postgres backend frontend-v2
```

v2 runs on http://localhost:3001, the old frontend on :3000.

## Structure

- `src/api`: `client.ts` (`api`, `unwrap`) and generated `schema.d.ts`
- `src/components`: `layout/` (app shell, page, header), `ui/` (shadcn), shared pieces like `load-error.tsx`
- `src/features/<module>`: queries, status meta, feature components and their tests
- `src/routes`: thin route files, one per screen
- `src/test`: MSW server, setup, `renderApp(path)` helper

## Rules

- UI text in English. Game rating is 0-5 in 0.5 steps; TV season rating is 0-10.
- Game statuses: Wishlist, Playing, Completed, Online, Dropped. Backlog was removed on purpose (V5 migration); new games default to Wishlist, and the mockup's "Add to backlog" action becomes "Start playing".
- Follow the approved mockup: https://claude.ai/artifact/GTuYirkqnbd5BctBXp5kfg, with the owner's later changes: Geist as the only font, dark theme only (no light theme, no toggle), no status distribution bar, library counts as an even grid (Total plus statuses, one row on desktop, Total full width over a 2x2 grid on phone), and "Now playing" cards replace the Playing count. Use theme tokens (`bg-card`, `text-muted-foreground`, `bg-status-*`), no raw colors in components.
- IGDB images come as `t_1080p`; use `igdbCover` (or a sibling helper) for smaller sizes.
- Generated API fields are all optional (springdoc marks nothing required) and nullable fields arrive as `null`: check with `== null` or `??`, never `=== undefined`.
- After changing backend DTOs or endpoints run `npm run api:gen` and commit the schema.
- Every feature: behavior tests through `renderApp` and MSW, then a check in the browser at desktop and phone width.
- Keep check, typecheck, test and build green; CI (`.github/workflows/frontend-v2.yml`) runs them on push to master.
- No code comments, no em dashes.

## Roadmap

1. Foundation: shell, dark theme, API client, overview with now playing and library counts, Docker on :3001, CI. Done.
2. Games: library (status tabs, search, sort, grid and list, edit panel with autosave, remove with undo), details, add from IGDB search, rest of the overview (quick actions on now playing, coming up, completed per year), sync. Backend: required fields in game DTOs, "in library" flag in search results.
3. TV shows: list with continue watching and +1 episode, details with seasons, add, sync. Backend: next episode endpoint, status counts.
4. Movies: watchlist grid with VOD providers, details, add, sync.
5. Switch: Cmd+K global search, mobile and accessibility pass, v2 on port 3000, old frontend under compose profile `legacy`, README and screenshots.
6. Later: server deploy with auth, PWA.
