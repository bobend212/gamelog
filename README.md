# The Library 🎬 🎮

A personal tracker for **games**, **TV shows** and **movies** in one place.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4-green?logo=springboot)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-blue?logo=react)](https://react.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-336791?logo=postgresql)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)](https://docs.docker.com/compose/)

Full-stack app and a learning playground for **Hexagonal Architecture** (Ports & Adapters). Metadata comes from [IGDB](https://api-docs.igdb.com/) (games) and [TMDB](https://www.themoviedb.org/) (movies, TV shows), is stored locally and refreshed on demand.

> Work in progress. New features and technologies are added as the project evolves.

## Contents

- [Features](#features)
- [Screenshots](#screenshots)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Tests](#tests)

## Features

| | Games | TV Shows | Movies |
|---|---|---|---|
| Search external API and add in one click | ✅ | ✅ | ✅ |
| Status tracking | Wishlist, Backlog, Playing, Completed, Dropped, Online | Watching, Up-to-Date, Completed, On Hold, Dropped, Wishlist | Wishlist |
| Ratings and notes | ✅ | Per season | - |
| Progress per season / episode | - | ✅ | - |
| VOD providers | - | ✅ | ✅ |
| Dashboard | ✅ | ✅ | ✅ |
| Metadata sync | ✅ | ✅ | ✅ |

**Sync** refreshes titles, release dates, posters, episode counts and VOD providers from the external APIs. Your ratings and progress are never overwritten.

## Screenshots

| Games dashboard | Games library | TV show details |
|---|---|---|
| ![Games dashboard](screenshots/games/games-dashboard.png) | ![Games library](screenshots/games/games-library.png) | ![TV show details](screenshots/tv-shows/tv-shows-details.png) |

## Architecture

```
gamelog/                  backend (Spring Boot)
└── com.matkon.gamelog
    ├── api               REST controllers, request/response DTOs
    ├── domain            pure business logic, no framework code
    │   └── game | tvshow | movie
    │       ├── model
    │       ├── service   domain services
    │       └── ports
    │           ├── in    use cases called by the api layer
    │           └── out   persistence and external API ports
    ├── infrastructure    adapters: JPA repositories, IGDB/TMDB clients, config
    └── common
gamelog-frontend/         React SPA
```

- Controllers depend only on **use case** interfaces (`ports/in`).
- The domain talks to the outside world only through **ports** (`ports/out`), implemented in `infrastructure`.
- Layer rules are enforced by **ArchUnit** tests.

## Tech stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4 (Web MVC, Data JPA, Validation, Cache), Caffeine, MapStruct, Lombok |
| Database | PostgreSQL, Flyway |
| API docs | springdoc-openapi (Swagger UI) |
| Frontend | React 19, React Router, Material UI 7, Axios, React Toastify |
| Testing | JUnit 5, Mockito, Testcontainers, WireMock, ArchUnit |
| Build / CI | Maven, Docker Compose, GitHub Actions |

## Getting started

### Prerequisites

- Docker with Docker Compose
- IGDB credentials: Twitch **Client ID** and **Client Secret** ([how to get them](https://api-docs.igdb.com/#account-creation))
- TMDB **API Read Access Token** ([settings](https://www.themoviedb.org/settings/api))

### 1. Create `gamelog/.env`

```env
POSTGRES_USER=library
POSTGRES_PASSWORD=library

TMDB_API_URL=https://api.themoviedb.org/3
TMDB_API_KEY=<tmdb-read-access-token>

IGDB_API_URL=https://api.igdb.com/v4
IGDB_AUTH_TOKEN_URL=https://id.twitch.tv/oauth2/token
IGDB_CLIENT_ID=<twitch-client-id>
IGDB_CLIENT_SECRET=<twitch-client-secret>
```

### 2. Run

```bash
cd gamelog
docker volume create gamelog_pgdata
docker compose up --build
```

| Service | URL |
|---|---|
| Frontend | http://localhost:3000 |
| Backend | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |

The database schema is created by Flyway on first start.

### Run without Docker

Backend (needs PostgreSQL on `localhost:5432` with database `thelibrarydb`, plus the variables from `.env` and `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD`):

```bash
cd gamelog
./mvnw spring-boot:run
```

Frontend (uses `http://localhost:8080` by default, override with `REACT_APP_API_URL`):

```bash
cd gamelog-frontend
npm install
npm start
```

## Tests

```bash
cd gamelog
./mvnw test
```

Integration tests use Testcontainers, so Docker must be running. GitHub Actions runs the test suite on every push to `master`.
