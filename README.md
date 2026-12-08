# The Library 🎬 🎮

A personal tracker for **games**, **TV shows** and **movies** in one place.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4-green?logo=springboot)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-blue?logo=react)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript)](https://www.typescriptlang.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-336791?logo=postgresql)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)](https://docs.docker.com/compose/)

Full-stack app and a learning playground for **Hexagonal Architecture** (Ports & Adapters) and a type-safe API contract between backend and frontend. Metadata comes from [IGDB](https://api-docs.igdb.com/) (games) and [TMDB](https://www.themoviedb.org/) (movies, TV shows), is stored locally and refreshed on demand.

> Work in progress. New features and technologies are added as the project evolves.

## Contents

- [Features](#features)
- [Screenshots](#screenshots)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)

## Features

### Games

- **Overview:** now playing, library counts, upcoming and just released wishlist games, play time stats (hours, completions per year), recently updated.
- **Library:** status tabs (Wishlist, Playing, Completed, Online, Dropped), search, sorting, grid or list view.
- **Editing with autosave:** status, rating 0-5, platform, play time, completion date, notes, favorite.
- **Game page:** key art, trailer and videos, screenshots, time to beat, genres, developers and publishers, game modes, release dates.

### TV shows

- **Overview:** continue watching, new episodes, shows coming back, counts.
- **Library:** status tabs (Watching, Up to date, Completed, On hold, Dropped, Wishlist) and a where to watch filter, their counts filter each other.
- **Show page:** episode progress per season, season rating 0-10, next episode. "All" and Completed mark only episodes that already aired.

### Movies

- **Watchlist:** where to watch and genre filters (counts filter each other), search, coming soon.
- **Movie page:** Polish and original title, release dates, runtime, genres, streaming services.

### Everywhere

- **Add** from IGDB or TMDB in one dialog (`Cmd+K`), with an "in library" flag on results.
- **Remove with undo.**
- **Where to watch:** streaming services from TMDB (JustWatch data), main services as filter chips, the rest under More.
- **My services:** mark the streaming services you pay for, then filter movies and TV shows to what you can watch on them.
- **Sync** refreshes metadata from IGDB and TMDB (all entries or one status) without touching ratings or notes. Only an admin runs it, for every library at once.

### Accounts

- **Login** with a username and password. Sessions are kept in PostgreSQL for 30 days.
- **A library per user:** games, TV shows, movies and streaming services are separate for every account.
- **Admin panel:** create accounts, set the role (Admin or User), block, set a new password, delete an account with its library, and sync for everyone.
- **Account page:** change your own password, which logs you out on other devices.
- The first admin account is created on the first start from `ADMIN_USERNAME` and `ADMIN_PASSWORD`. There is no self registration.

## Screenshots

| Games overview | Games library |
|---|---|
| ![Games overview](screenshots/games-overview.png) | ![Games library](screenshots/games-library.png) |
| **TV show page** | **Movies watchlist** |
| ![TV show page](screenshots/tv-show-page.png) | ![Movies watchlist](screenshots/movies-watchlist.png) |

## Architecture

```
gamelog/                  backend (Spring Boot) and docker-compose.yml
gamelog-frontend-v2/      frontend (React, Vite, TypeScript)
gamelog-frontend/         old frontend (Create React App), no longer run, kept as reference only
```

### Backend

```
com.matkon.gamelog
├── api               REST controllers, request/response DTOs
├── domain            pure business logic, no framework code
│   └── game | tvshow | movie | user
│       ├── model
│       ├── service   domain services
│       └── ports
│           ├── in    use cases called by the api layer
│           └── out   persistence and external API ports
├── infrastructure    adapters: JPA repositories, IGDB/TMDB clients, config
└── common
```

- Controllers depend only on **use case** interfaces (`ports/in`).
- The domain talks to the outside world only through **ports** (`ports/out`), implemented in `infrastructure`.
- Layer rules are enforced by **ArchUnit** tests.
- Schema changes go through **Flyway** migrations. Genres and streaming services are dictionaries keyed by TMDB id.
- **Spring Security** with a session cookie and CSRF protection for the SPA. Hibernate `@TenantId` limits every query and update to the logged in user, and sync runs across all users.

### API contract

- The OpenAPI schema is **strict**: every response field is required, only `@Nullable` or `Optional` fields are nullable. `OpenApiContractTest` guards it.
- The frontend generates TypeScript types from that schema (`npm run api:gen`) and calls the API through `openapi-fetch`, so after regenerating, a breaking backend change shows up as a type error.

### Frontend

- `src/routes`: file-based routes (TanStack Router), one thin file per screen.
- `src/features/<module>`: queries, components and tests per module (`games`, `tv-shows`, `movies`, shared `add` dialog).
- Server state lives in TanStack Query. Edits are applied optimistically and saved in the background.
- In Docker, nginx serves the build and proxies `/api` to the backend, so there is no CORS and no API URL baked into the build.

## Tech stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation, Cache), Spring Session JDBC, Caffeine, MapStruct, Lombok |
| Database | PostgreSQL 15, Flyway |
| API | REST, springdoc-openapi (OpenAPI 3.0, Swagger UI) |
| Frontend | React 19, TypeScript, Vite, TanStack Router and Query, Tailwind CSS 4, shadcn/ui, openapi-fetch |
| Backend tests | JUnit 5, Mockito, Testcontainers, WireMock, ArchUnit |
| Frontend tests and lint | Vitest, Testing Library, MSW, Biome |
| Build / CI | Maven, npm, Docker Compose, nginx, GitHub Actions |
