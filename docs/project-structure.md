# Svara Project Structure

This document separates the current repository from the target layout. Files and modules explicitly marked as implemented exist now; the rest are planned structure, not completed features.

## 1. Monorepo Layout

Current repository:

```text
svara/
├── frontend/
├── backend/
├── docs/
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

## 2. Frontend Structure

```text
frontend/
├── public/
├── src/
│   ├── app/
│   │   ├── router/
│   │   ├── providers/
│   │   └── App.jsx
│   ├── modules/
│   │   ├── auth/
│   │   │   ├── LoginPage.jsx
│   │   │   ├── RegisterPage.jsx
│   │   │   ├── ForgotPasswordPage.jsx
│   │   │   ├── ResetPasswordPage.jsx
│   │   │   ├── ProfilePage.jsx
│   │   │   ├── ProtectedRoute.jsx
│   │   │   └── authStore.js
│   │   ├── catalog/
│   │   │   ├── ExplorePage.jsx
│   │   │   ├── SongGrid.jsx
│   │   │   └── songApi.js
│   │   ├── player/
│   │   │   ├── PlayerBar.jsx
│   │   │   └── playerStore.js
│   │   ├── library/
│   │   ├── artist/
│   │   │   └── ArtistUploadPage.jsx
│   │   ├── moderation/
│   │   │   └── ModerationPage.jsx
│   │   ├── wellness/
│   │   └── responsible-listening/
│   ├── shared/
│   │   ├── api/
│   │   ├── components/
│   │   ├── hooks/
│   │   ├── stores/
│   │   ├── types/
│   │   └── utils/
│   └── styles/
├── tests/
├── .env.example
├── package.json
├── vite.config.js
└── tailwind.config.js
```

Authentication/profile pages, protected routes, catalog listing/search, the persistent player, artist upload, and moderation screens have initial implementations. Library, wellness, and responsible-listening folders describe planned feature modules. Module folders contain feature-local pages, components, API calls, and state; shared code contains reusable infrastructure.

## 3. Backend Structure

```text
backend/
├── pom.xml
├── Dockerfile
└── src/
    ├── main/
    │   ├── java/com/svara/
    │   │   ├── SvaraApplication.java
    │   │   ├── common/
    │   │   │   ├── config/
    │   │   │   ├── exception/
    │   │   │   ├── security/
    │   │   │   └── validation/
    │   │   ├── identity/
    │   │   │   ├── api/
    │   │   │   ├── application/
    │   │   │   ├── domain/
    │   │   │   └── infrastructure/
    │   │   ├── catalog/
    │   │   │   ├── api/
    │   │   │   ├── application/
    │   │   │   ├── domain/
    │   │   │   └── infrastructure/
    │   │   ├── artist/
    │   │   │   ├── api/
    │   │   │   └── application/
    │   │   ├── license/
    │   │   ├── streaming/
    │   │   │   ├── api/
    │   │   │   └── application/
    │   │   ├── upload/
    │   │   ├── playlist/
    │   │   ├── library/
    │   │   ├── history/
    │   │   ├── moderation/
    │   │   │   ├── api/
    │   │   │   ├── application/
    │   │   │   ├── domain/
    │   │   │   └── infrastructure/
    │   │   └── wellness/
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       └── db/migration/
    └── test/
        ├── java/com/svara/
        └── resources/
```

Use package-by-feature. Catalog, artist upload, license metadata, streaming, moderation, common, identity, and profile-image upload have initial implementations. Playlists, library, history, and wellness still contain package markers. Modules expose services/interfaces to other modules where practical.

## 4. Frontend Module Ownership

| Module | Primary responsibility |
|---|---|
| auth | Login, registration, reset, auth state |
| catalog | Songs, albums, artists, explore/search |
| player | Audio element, queue, player controls |
| library | Favorites, playlists, downloads |
| artist | Profile, upload, submission dashboard |
| moderation | Submission review and moderation controls |
| wellness | Wellness and mood-based suggestions |
| responsible-listening | Limit/reminder settings |

## 5. Backend Module Ownership

| Module | Primary responsibility |
|---|---|
| identity | Users, roles, JWT, refresh/reset |
| catalog | Public song/album/artist metadata |
| artist | Artist profile and artist submissions |
| license | License validation and rights metadata |
| streaming | Playback authorization and stream delivery |
| upload | Staging and validating storage uploads |
| playlist | Playlist CRUD and ordering |
| library | Favorites and saved library |
| history | Listening events and summaries |
| moderation | Approval, rejection, takedown, audit |
| wellness | Wellness metadata and recommendations |

## 6. Database Structure

```text
db/migration/
├── V1__identity_and_profile.sql  # Implemented
├── V2__licensed_catalog_and_submissions.sql  # Implemented
├── V3__library.sql       # Planned
├── V4__playlists.sql     # Planned
└── V5__history.sql       # Planned
```

V2 contains artists, songs, music licenses, artist submissions, indexes, and three reviewed public-domain catalog entries.

## 7. Planned Docker and CI Structure

The following build/deployment folders are planned and are not present in the current repository:

```text
docker/
├── backend.Dockerfile
└── frontend.Dockerfile

.github/workflows/
├── ci.yml
├── backend-deploy.yml
└── frontend-deploy.yml
```

For local development:

- PostgreSQL container.
- Optional Redis container.
- Backend container or local Maven run.
- Frontend Vite dev server.
- Object storage emulator, if available.

## 8. Configuration Files

Current backend configuration:

- `application.yml`

The root `.env.example` documents local environment variables. Additional profile-specific configuration and a frontend-specific env example may be added when needed.

Current frontend configuration:

- `vite.config`
- Tailwind configuration

Never commit credentials or signed tokens.

## 9. Testing Layout

Backend:

- Unit tests for authentication, moderation, audio validation, and byte-range behavior.
- Spring MVC slice tests for public catalog access and ARTIST/ADMIN role restrictions.
- Repository tests for PostgreSQL behavior.
- Integration tests for authentication and storage boundaries.
- Security tests for roles and ownership.

Frontend:

- Component tests for catalog attribution and selecting playback.
- Store/player tests.
- React Router protected-route tests.
- Browser tests for seek, range playback, queue, and responsive behavior.

## 10. Deployment Layout

- Frontend build artifact deployed to Vercel or Cloudflare Pages.
- Backend Docker image or JAR deployed to a suitable backend host.
- Managed PostgreSQL separate from application containers.
- R2/S3 separate from application containers.
- CDN/domain in front of public assets where appropriate.
- GitHub Actions builds and deploys through environment-specific secrets.
