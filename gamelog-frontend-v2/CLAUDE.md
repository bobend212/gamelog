# gamelog-frontend-v2

New frontend for The Library. Claude builds and maintains it; the owner manages features and reviews the running app, not the code. The old `../gamelog-frontend` (CRA) is no longer run (owner decision 2026-12-01: its docker-compose service and the backend endpoint only it used are gone); the folder stays untouched as reference only, do not delete it unasked.

## Stack

- React 19, Vite 8, TypeScript 5.9 strict (stays on 5.x until openapi-typescript supports newer TypeScript)
- Tailwind CSS 4 and shadcn/ui (`radix-nova` style, components in `src/components/ui`, add with `npx shadcn add <name>`)
- TanStack Router (file routes in `src/routes`, tree generated into `src/routeTree.gen.ts`, commit it) and TanStack Query
- openapi-fetch with types generated from the backend OpenAPI into `src/api/schema.d.ts`
- Vitest, Testing Library, MSW; Biome for lint and format
- Docker: nginx serves `dist` and proxies `/api` to `backend:8080`, so there is no CORS and no API URL baked into the build

## Commands

```bash
npm run dev          # port 5173, proxies /api to the backend on :8080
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

v2 runs on port 3001.

Backend tests, from `../gamelog` (`mvnw` has no execute bit and the default JDK is 17); always check the exit code and the "Tests run" summary of this run, never old surefire reports:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) bash ./mvnw test
```

## Structure

- `src/api`: `client.ts` (`api`, `unwrap`) and generated `schema.d.ts`
- `src/components`: `layout/` (app shell, page, section nav), `ui/` (shadcn), shared pieces like `load-error.tsx`, `panel.tsx`, `sync-dialog.tsx`, `text-field.tsx` (labelled input with its error under it)
- `src/features/add`: the shared Cmd+K add dialog; each module plugs in its own results (`games/add`, `tv-shows/add`)
- `src/features/<module>`: queries, status meta, feature components and their tests
- `src/routes`: thin route files, one per screen
- `src/test`: MSW server, setup, `renderApp(path)` helper

## Rules

- Sidebar (owner decision 2026-12-01): kept compact, no shortcuts list and no descriptions. Bottom of the sidebar: one Language row (label and the compact PL / Orig switch), then a single small footnote with the IGDB and TMDB credits (keep the TMDB notice "This app uses the TMDB API but is not endorsed or certified by TMDB", the TMDB API terms require it), then the user row. The Cmd+K hint stays on the search button.

- UI text in English. Game rating is 0-5 in 0.5 steps; TV season rating is 0-10, shown as 5 stars where each half star is one point (`RatingInput` with `labelFor`).
- Game statuses: Wishlist, Playing, Completed, Online, Dropped. Backlog was removed on purpose (V5 migration); new games default to Wishlist, and the mockup's "Add to backlog" action becomes "Start playing".
- Follow the approved mockup with the owner's later changes: Geist as the only font, dark theme only (no light theme, no toggle), no status distribution bar, library counts as an even grid (Total plus statuses, one row on desktop, Total full width over a 2x2 grid on phone), and "Now playing" cards replace the Playing count. Use theme tokens (`bg-card`, `text-muted-foreground`, `bg-status-*`), no raw colors in components.
- IGDB images come as `t_1080p`; use `igdbCover` (or a sibling helper) for smaller sizes.
- API types are strict for games: the backend `StrictApiSchemaConverter` marks every response property required and only `@Nullable` (JSpecify) or `Optional` fields nullable, for DTOs in `api.common`, `api.game`, `api.sync`; `OpenApiContractTest` guards it. TV (`api.tvshow`) and movie (`api.movie`) DTOs are strict too.
- After changing backend DTOs or endpoints run `npm run api:gen` and commit the schema.
- Edits autosave: `useGameEntry` applies the change locally, PATCHes only the changed field (absent means unchanged, `null` clears) and keeps the server response. Text and number fields debounce through `useAutosave`.
- Removing a game hides it at once and shows an Undo toast; the DELETE runs only when the toast closes.
- Game details live at `/games/library/$gameId` and TV show pages at `/tv-shows/library/$showId`, so the Library nav item stays active.
- TV episodes are tracked only on the show page (no +1 episode on cards, owner decision). Setting or adding a show as Completed marks every aired episode watched (backend). Season changes apply to the cache at once and run in order through `useShowEditor`; the show refetches after the last one.
- IGDB search results are cached in the backend (`games_search_results`); saving, updating or deleting a game evicts that cache so the "in library" flag stays right.
- Same for TMDB TV search (`tv_shows_search_results`). The add dialog opens on the current section's source (games or TV) and keeps the text when switching.
- Movies are a watchlist only (owner decision): no watched state or rating, removing with undo means watched or not interested. One Watchlist page (released movies with a where to watch filter, coming soon above) and a movie page at `/movies/$movieId`. Sync all refreshes every field from TMDB (title, original title, status, poster, genres, release dates, streaming services); the movie page has no refresh of its own and no View on TMDB link (owner decision 2026-11-30; the single movie sync endpoint was removed on 2026-12-01). Show "Streaming data by JustWatch" wherever providers are listed in detail.
- Movie genres are a dictionary keyed by TMDB genre id (`genres`, seeded in Polish by V6) linked through `movie_genres`; saving links by id and adds unknown ids, the dictionary name wins over the TMDB name, Sync all refreshes genres. The watchlist filters by genre (`?genre=<id>`, top eight genres by count as chips, the rest under More) and by service; their counts filter each other (`/api/movies/genres?provider=`, `/api/movies/providers?genre=`), and the movies coming soon follow the genre.
- VOD providers are a dictionary keyed by TMDB provider id (`vod_providers`, V7) shared by movies and TV through `movie_vod_providers` and `tv_show_vod_providers`. TMDB is the source of truth for name and logo: saving and syncing update the dictionary and add unknown providers. The API returns `vodProviders` as `{id, name, logoPath}` and filters take the id (`?provider=8`).
- `tmdbImage` lives in `src/lib/tmdb.ts`; route search helpers (`nonEmpty`, `positiveInt`) in `src/lib/search-params.ts`.
- Streaming services (owner decision): filter chips only for the main services in a fixed order, by TMDB provider id (Disney Plus 337, Netflix 8, HBO Max 1899, Amazon Prime Video 119, SkyShowtime 1773, Apple TV 350, with short labels Disney+ and Prime Video), everything else under More. `ProviderFilter` and `ProviderLogos` in `src/components/vod-providers.tsx` serve movies and TV; cards list main services first. On the TV library the counts filter each other: service counts follow the selected status (`/api/tv-shows/providers?trackingType=`) and status counts follow the selected service (`/api/tv-shows/stats?provider=`).
- My services (owner decision 2026-11-27): subscriptions are per user since V14 (`vod_provider_subscriptions`, the V10 global flag is gone) and are set on the Services page (`/services`, in the main menu; main services first in chip order, the rest by name, one switch each, saved optimistically through `PATCH /api/vod-providers/{id}?subscribed=`). Once any service is subscribed, the movie and TV filters get a "My services" chip after All (`?provider=mine`, API `subscribed=true`): it counts titles on at least one subscribed service, and the genre and TV status counts follow it. The owner does not want a "which subscription pays off" panel.
- TMDB season episode counts include announced episodes. The show stores TMDB `last_episode_to_air` and `next_episode_to_air` (V9, refreshed by sync); without them a season counts as aired from its air date. The API returns `nextEpisodeAired`, `nextEpisodeAirDate`, `airedEpisodes` and per season `airedEpisodeCount`; unaired next episodes go to "Coming back". Counters come from the seasons (`numberOfEpisodes` is their sum). The season "All" button and Completed mark only aired episodes; sync caps watched at a lowered episode count. Wishlist shows have no seasons (V8 removed stale ones), and the seasons table enforces one row per show and number, 0 to episode count watched and a 0-10 rating.
- Episodes (owner decision 2026-11-29): no episode table. Each season card opens its episode list from TMDB (`/api/tv-shows/{id}/seasons/{n}/episodes`, backend cache `tv_season_episodes` 1h, query key `tv-episodes` with 1h staleTime, outside `tv-shows` so season edits do not refetch it). Episode N is watched when N <= the season's watched count; ticking an episode sets the count to N, unticking to N-1. Episodes without a past air date, or beyond the season's episode count before a sync, cannot be marked. The header shows the next episode's title from the same query.
- Language (owner decision 2026-11-29): a Polish / Original switch for movie and TV content only (games and UI text stay English), in the sidebar and the phone header, kept in `localStorage` (`content-language`, Polish by default) through `useContentLanguage` in `src/lib/content-language.ts`. Titles: movies store the Polish title (TMDB translation, else the original one for Polish productions, else English, else original) and `original_title`, TV shows the Polish name (same fallback) and `original_name` (V11); TMDB leaves the Polish translation empty for Polish productions, so they would get the English title otherwise; `localizedTitle` puts the chosen one first and the other under it when they differ. Endpoints with language-dependent data take `language=PL|ORIGINAL` and it is part of their query keys: movie list and coming soon (`availableDate`), genre names (`genres.name_en`), movie overview, TV show overview (`/api/tv-shows/{id}/details` from TMDB, Polish with English fallback, backend cache `tv_show_details` 1h, query key `tv-details` outside `tv-shows`, shown under the show header), season episodes (Polish with English fallback for missing names and overviews). Movie dates (V11): world theatrical `releaseDate`, Polish theatrical `releaseDatePl`, US digital `digitalReleaseDate` as the world digital date, Polish digital `digitalReleaseDatePl`; the movie page shows cinema and digital rows for the mode, falling back to the world date with "Poland TBA". Released and coming soon follow the digital date of the mode, then the theatrical one. Season names, posters and TV dates do not change with the language.
- Trailers and images (owner decision 2026-11-30): fetched live from TMDB, never stored. Movies get `trailerKey` and `backdrops` in `/api/movies/{id}`, TV shows in `/api/tv-shows/{id}/details` (same call and cache as the overview). The trailer is English, else Polish (`include_video_language=en,pl`; without it TMDB returns only English videos and Polish productions often have only a Polish one), within a language the newest official YouTube Trailer, else Teaser. Backdrops: up to 12, textless first, then by TMDB vote (`include_image_language=null,en`). The page shows a Trailer button that opens a YouTube (youtube-nocookie) player in a dialog, loaded only on click, and an Images strip (`BackdropGallery`, `TrailerButton` in `src/components`) whose thumbnails open a dialog with Previous/Next and arrow keys. On the movie page the strip follows Overview, on the TV page it is the last section.
- Game sync (owner decision 2026-11-30): the sync dialog defaults to "Playing and wishlist" (one `PATCH /api/sync/games?status=PLAYING&status=WISHLIST`, the endpoint takes one or more statuses), then All games, then single statuses; `SyncDialog` takes an optional `first` option shown above All and selected by default. TV and movie sync stay as they were.
- Library sort and view (owner decision 2026-11-30): the TV library and the movie watchlist have the games' sort select, direction button and grid/list toggle (`SortControl`, `ViewToggle` in `src/components/library-controls.tsx`, URL `?sort=&dir=&view=list`, default direction ASC for Title, DESC otherwise). TV sorts: Last updated (default), Date added (by id, TV shows have no created_at), Title, First aired (unknown dates last); movies: Release date (default, the available date of the mode), Date added, Title. Title sort follows the language mode, so the TV list takes `language` too. The TV library opens on Watching (no `type` in the URL), All is `?type=ALL`. In Original mode Postgres `en_US` collation puts Hangul titles before digits and letters.
- Accounts (owner decision 2026-11-30, stage 1 of the auth plan): session login through Spring Security with sessions in Postgres (cookie `SESSION`, 30 days) and CSRF in SPA mode (cookie `XSRF-TOKEN`; `client.ts` sends `X-XSRF-TOKEN` on every non-GET request). The root route guards every page with `currentUserQuery` (`/api/auth/me`, 401 means logged out) and sends to `/login?redirect=`; `/login` renders without the app shell. Any other 401 reloads to the login page. Logout clears the query cache. The sidebar keeps the user and Log out pinned at the bottom while the rest scrolls; the phone header has a Log out button. Tests are logged in through the default `/api/auth/me` handler in `src/test/server.ts`.
- Libraries per user (stage 2, V14): games, movies, TV shows and seasons carry `user_id` and Hibernate `@TenantId` limits every query, load and update to the logged in user (another user's id gives 404); the same title can be in several libraries. Backend caches are keyed by user. Sync (`/api/sync/**`) is ADMIN only and runs across all users.
- Admin panel (stage 3, owner decisions 2026-11-30): `/admin` ("Users and sync"), only for ADMIN (route guard, `/api/admin/**` is ADMIN only); the sidebar shows an Admin link to admins and the phone header has an account menu (username, Admin for admins, Log out). Users panel: a card per account with role, blocked state, library counts, join date and last login (`users.last_login_at`, V15); Add user (username 3-50 letters, digits, dots, dashes or underscores, password 8-72), role select, Block/Unblock, Set password and Delete with confirmation (removes the whole library). No actions on your own card (backend refuses them too). Changing the role, blocking, a new password or deleting ends that user's sessions. The Sync dialogs for games, TV shows and movies live only in the Sync panel of `/admin` (trigger names "Sync games", "Sync TV shows", "Sync movies"); the section pages have no Sync button. Accounts are created only here, there is no registration and no email.
- Account page (stage 4, owner decisions 2026-12-01): `/account`, opened from the user in the sidebar or Account in the phone menu. Change your own password with the current one (`PUT /api/auth/password`, new password 8-72, repeated); it keeps this session and logs out the others. A password set by the admin is not forced to change at the next login (owner decision). Password rules live in `src/lib/password.ts`.
- Game page (owner decision 2026-12-08): IGDB details are fetched live on every view (not stored, no backend cache), the time to beat in a second call to `game_time_to_beats`. The banner is the key art without logo (artwork type 2), else the first screenshot; genres are chips under the title; Trailer (newest "Launch Trailer", else newest video named Trailer, else newest video) and View on IGDB buttons. Sections: About, Storyline, Time to beat (main story, main + extras, completionist in hours with the number of reports; left out when a value is over 500 h or they are out of order, IGDB has junk for fresh releases), Details (developers, publishers, game modes, perspective, themes), Videos (`VideoGallery`, up to 12, newest first, YouTube thumbnails, player in a dialog), Images (up to 12 screenshots through `BackdropGallery` with `igdbScreenshot`), Release dates.
- Empty library (owner decision 2026-12-08): an account with no games or no TV shows sees the `EmptyLibrary` welcome card instead of the overview panels and instead of "No ... match" in the library; an empty filter result keeps the no match message.
- Game platforms are one free text value per game, picked from PS5, PS4, Xbox Series X/S, Xbox One, Switch, PC, Mobile. Notes are `TEXT` (V16).
- Every feature: behavior tests through `renderApp` and MSW, then a check in the browser at desktop and phone width. On the phone check `window.innerWidth` stays 375: mobile Chrome widens the page for anything wider, even inside a scroll box. Give every `fieldset` `min-w-0` (browsers default it to its content width) and every single-column grid `grid-cols-1`.
- `src/test/setup.ts` starts MSW when the file loads, not in `beforeAll`: the API client keeps the `fetch` it saw when it was created, and the app shell imports it before hooks run.
- Keep check, typecheck, test and build green; CI (`.github/workflows/frontend-v2.yml`) runs them on push to master.
- No code comments, no em dashes.

## Roadmap

1. Foundation: shell, dark theme, API client, overview with now playing and library counts, Docker on :3001, CI. Done.
2. Games.
   - 2a, done: strict game API types, library (status tabs, search, sort, grid and list, show more), edit panel with autosave, remove with undo, details page. Backend: nulls last when sorting by rating, release or completion date.
   - 2b, done: add from IGDB search (Cmd+K, sidebar, header buttons) with an "in library" flag and undo, coming up, out now (five latest released wishlist games) with Start playing, games and hours tile (total, completed and dropped hours, completions per year as games or hours), recently updated, sync dialog for all games or one status, sidebar shortcuts and data sources. The owner does not want quick actions (+1 h, Finished) on now playing.
3. TV shows.
   - 3a, done: strict TV API types, status counts endpoint, Completed marks all episodes, library (status tabs with counts, search, posters with progress), show page (status, seasons with -1/+1/All and 0-10 rating, remove with undo).
   - 3b, done: TV overview (continue watching, six latest with see all, counts, new episodes and coming back for up to date shows), shared Cmd+K dialog for games and TV with an "in library" flag, shared sync dialog (all or per status). Backend: TMDB search flag, sync all TV shows, next episode season air date.
4. Movies, done: strict movie API types, watchlist (where to watch chips plus More, search, coming soon, show more), movie page (runtime, release and Polish release, genres, where to watch, overview, refresh from TMDB, View on TMDB, remove with undo), add from TMDB in the Cmd+K dialog with an "on watchlist" flag, sync all. Backend: provider and released/upcoming filters, provider counts endpoint, search flag with cache eviction.
   - Later, done: TV library where to watch filter next to the status tabs, service logos on TV cards, main services as chips for movies and TV. Backend: TV provider filter and counts endpoint, shared `VodProviderResponse`.
   - Later, done: genres as a TMDB id dictionary (V6 migrated the mixed Polish and English names), genre filter with counts next to the service filter.
   - Later, done: VOD providers as a TMDB id dictionary shared by movies and TV (V7 migrated the "logo;name" strings), filters and service chips by id, provider objects in the API.
   - Later, done: seasons cleanup and constraints (V8), aired episodes from TMDB last and next episode to air (V9), counters from seasons, All and Completed mark aired episodes, sync caps watched counts.
   - Later, done: My services page with a subscription switch per streaming service (V10), "My services" chip on the movie and TV filters.
   - Later, done: episode list per season from TMDB with details (still, overview, air date, runtime, TMDB rating, finale), watched up to an episode, next episode title in the show header.
   - Later, done: Polish / Original language switch for movies and TV (V11): titles, overviews, genres, episodes, Polish and digital release dates.
   - Later, done: table view and sorting for the TV library and the movie watchlist, TV library opens on Watching. Backend: `sortBy`, `sortDirection` on the TV and movie lists.
5. Switch, on hold (owner decision 2026-11-27, not needed for now; do not start it unasked): Cmd+K global search, mobile and accessibility pass, v2 on port 3000, README and screenshots.
6. Later: server deploy with auth, PWA.
