# Svara Music Platform
## Project Report

**Project:** Svara (repository: Music-Player)  
**Report date:** 29 December 2026  
**Document type:** Technical project and implementation report  
**Status:** MVP foundation with a working catalog, player, artist submission, and admin review flow

<div style="page-break-after: always;"></div>

## 1. Executive Summary

Svara is a web-based music discovery and streaming application centered on responsible listening, independent creators, traditional music, and the rights attached to recordings. It is intended to make music available through a catalog that records sources and license information rather than relying on unauthorized scraping or proxying from commercial services.

The repository is a full-stack monorepo. The browser application is written in React and JavaScript, built and served during development by Vite, and styled with Tailwind CSS. The API is a Java 21 Spring Boot modular monolith. PostgreSQL stores account, catalog, license, and moderation data. Flyway applies schema migrations. Docker Compose provides a local multi-service environment containing PostgreSQL, the API, and the frontend.

The implemented end-to-end music path consists of a small rights-documented catalog, search and pagination, a persistent HTML5 audio player, artist MP3 submissions, local or Supabase-compatible private audio storage, and an administrator review queue. Submitted audio is not public merely because the artist supplied a rights declaration. A separate administrator must review and approve the submission. On approval, public catalog access and streaming still check both the song state and active streaming license.

Authentication includes registration, login, rotating refresh tokens, logout, profile management, listening preferences, and optional password-reset email. Public registration creates only ordinary `USER` accounts. `ARTIST` and `ADMIN` roles are provisioned out of band by a trusted operator. This prevents a user from granting themselves upload or moderation permissions through the public registration interface.

Svara is a functional development milestone, not a feature-complete production streaming service. Playlists, favorites, listening history, downloads, wellness functionality, artist artwork, transcoding, malware scanning, rate limiting, and operational auditing are not complete. Audio uploads use local filesystem storage by default for development; production can be configured to use a private Supabase Storage bucket through its S3-compatible API. Free hosting filesystems remain ephemeral and must not be used for production audio.

The project is suitable for local development and demonstrations. Before storing real creator content in a public deployment, configure durable object storage, backups, rights-review operations, and production security controls.

<div style="page-break-after: always;"></div>

## 2. Project Context and Objectives

### 2.1 Product intent

Svara’s primary product goal is to provide an accessible place to discover and listen to music while making rights and attribution visible. The current catalog demonstrates this with a small number of public-domain recordings whose metadata includes a rights holder, attribution, and evidence/source URL. The platform also provides a path for artists to submit recordings they control, subject to review.

The project is not designed as a downloader or an aggregator of third-party subscription services. Curated tracks link to and stream from their documented external host. Artist-owned uploads are stored by the application and are streamed from the application only after approval.

### 2.2 User groups

| User group | Intended activity | Current access |
|---|---|---|
| Visitor | Browse public catalog and play approved tracks | Public catalog and stream endpoints |
| Registered listener (`USER`) | Maintain profile and preferences; use protected account functions | Account and profile APIs |
| Artist (`ARTIST`) | Submit MP3 recordings with rights evidence and check submission state | Artist routes and APIs |
| Administrator (`ADMIN`) | Review pending submissions and approve or reject them | Moderation routes and APIs |

Each account has a single role in the current data model. Artist and admin roles are assigned by an operator through the database, not through an untrusted public-facing role selector.

### 2.3 Objectives represented in the implementation

The implementation prioritizes a small, runnable slice over breadth: a project shell, authentication, a legally documented starter catalog, browser playback, private artist submissions, and an explicit rights review gate. It also prioritizes understandable separation of responsibilities inside one deployable backend instead of adding microservices and their operational costs.

### 2.4 Scope boundaries

Product and architecture documents include plans for playlists, favorites, history, regional/traditional discovery, wellness, offline playback, and production-scale storage. These are future scope and should not be interpreted as available features simply because they appear in project documentation or navigation placeholders.

The current milestone demonstrates the important publishing lifecycle—submit, review, approve or reject, then publish—but does not yet provide a complete creator business platform, content-management system, or production-ready media pipeline.

<div style="page-break-after: always;"></div>

## 3. Technology Stack and Repository

### 3.1 Technologies

| Layer | Main technologies | Role |
|---|---|---|
| Frontend | React 18, React Router, Zustand, Axios | SPA, routes, application/player state, API communication |
| Frontend tooling | Vite, Tailwind CSS, Vitest, Testing Library, ESLint | Development server, styling, tests, linting, production bundle |
| Backend | Java 21, Spring Boot 3.5, Spring MVC, Spring Security | REST API, business services, access control |
| Persistence | PostgreSQL, Spring Data JPA, Hibernate | Durable relational application data |
| Schema management | Flyway | Ordered SQL migrations and starter catalog data |
| API documentation | Springdoc OpenAPI | OpenAPI and Swagger UI |
| Media delivery | HTML5 Audio, HTTP byte ranges | Browser playback and range streaming |
| Local orchestration | Docker Compose | PostgreSQL, API and frontend containers |

### 3.2 Repository structure

```text
Music-Player/
├── backend/                 Spring Boot API and tests
├── frontend/                React application and tests
├── docs/                    Architecture, API, roadmap, and design documents
├── docker-compose.yml       Local PostgreSQL/API/frontend stack
├── .env.example             Local configuration template
└── README.md                Setup and operating instructions
```

The backend is organized by feature. `identity`, `catalog`, `artist`, `license`, `streaming`, `upload`, and `moderation` have implemented code. `playlist`, `library`, `history`, and `wellness` exist as architectural placeholders or planned modules, not finished implementations.

The frontend is similarly divided into feature modules such as `auth`, `catalog`, `player`, `artist`, and `moderation`, with shared API clients, stores, components, and styles.

### 3.3 Configuration

The root `.env.example` lists local settings for database access, JWT creation, CORS, optional SMTP, profile-image S3 storage, audio upload size and storage, and frontend API base URL. Secret values are expected to be supplied by local environment configuration or a hosting provider’s secret manager; the example file is not a production secret store.

The backend reads configuration through Spring environment-property substitution in `application.yml`. Vite exposes only `VITE_`-prefixed values in client code. Therefore, database credentials and JWT signing keys must never be placed in frontend environment variables.

<div style="page-break-after: always;"></div>

## 4. System Architecture

### 4.1 Runtime structure

The application is a modular monolith. A single Spring Boot process exposes versioned REST endpoints and calls application services within feature packages. PostgreSQL is the authoritative store for identity and music metadata. The browser app communicates with the API over `/api/v1`; local Vite configuration proxies API traffic to the backend.

```text
Browser
  ├── React pages and shared components
  ├── Axios API client and in-memory auth state
  └── HTML5 Audio player
            │ REST /api/v1 and audio requests
            ▼
Spring Boot API
  ├── Identity and security
  ├── Catalog and licensing
  ├── Artist submissions and moderation
  ├── Streaming and local audio storage
  └── PostgreSQL via JPA
            │
            ├── PostgreSQL (Docker volume in local Compose)
            └── Audio directory (Docker named volume in local Compose)
```

### 4.2 Architectural rationale

For the current feature set, a modular monolith keeps local setup and transactional behavior straightforward. For example, an artist upload creates catalog metadata, a license declaration, and a pending moderation record as one unit of application work. Separate microservices would require cross-service coordination without a current scale or ownership need.

The package boundaries encode responsibilities: controllers handle HTTP, services enforce business rules, repositories perform persistence, and domain entities represent state. Common concerns—authentication, API envelopes, validation errors, CORS, and security configuration—are grouped under `common`.

### 4.3 Media delivery paths

There are two distinct playback paths:

1. **Curated external recordings:** after the API verifies the song is approved and its license currently permits streaming, it redirects the browser to the HTTPS source URL. The external source handles audio bytes and ranges.
2. **Artist uploads:** after approval and license checks, the API resolves a private storage key and streams the local MP3. The endpoint supports byte-range requests, allowing seeking and browser buffering.

The application must not expose unapproved audio. Local artist files are kept outside the frontend web root and only resolved by the backend after a playability check.

### 4.4 Important current correction

During project operation, local artist playback returned HTTP 500 because Spring MVC interpreted the streaming response callback as a regular return value. The endpoint’s response type was corrected to `ResponseEntity<StreamingResponseBody>`. A controller-level test now exercises MVC asynchronous streaming, and real range requests to local uploaded tracks returned `206 Partial Content` after rebuilding the backend.

<div style="page-break-after: always;"></div>

## 5. Frontend Application

### 5.1 Main application shell

The React application defines routes through React Router and renders them inside a shared shell. The shell contains the navigation sidebar, header, main page region, footer, and persistent player. Because the player lives at the shell level rather than inside the catalog page, it remains mounted as users move between routes.

### 5.2 Current routes

Implemented routes include:

- `/` — home page, API availability indicator, and catalog presentation.
- `/explore` — public catalog with optional title/artist search.
- `/login` and `/register` — authentication entry points.
- `/forgot-password` and `/reset-password` — password reset screens, dependent on backend mail configuration.
- `/profile` — protected user profile/preferences page.
- `/artist/upload` — protected artist submission form.
- `/admin/submissions` — protected administrator review queue.

Unimplemented library or playlist routes may resolve to a placeholder page. Their presence in navigation or plans is not equivalent to persisted library functionality.

### 5.3 Catalog and user interaction

`SongGrid` requests pages from the public song API, presents track title, artist, genre, language, and rights/source information, and hands the selected track plus the current result list to the player store. Catalog errors and loading states are shown to the user. Explore search is derived from the query string.

### 5.4 Persistent player

The player uses an HTML5 `<audio>` element and an application-wide Zustand store. Implemented controls include play/pause, previous/next, progress seeking, volume, current time, duration, and a queue based on the displayed song list. The frontend builds stream URLs from the configured API origin. Playback and loading errors are surfaced in the player bar.

The current player is a baseline rather than a full music-client feature set. Repeat, shuffle, persistent listening history, lyrics, advanced queue editing, offline playback, and richer media metadata are planned or absent.

### 5.5 Authentication state

The auth store keeps the access token in memory. Axios adds it as a bearer token when present and coordinates refresh attempts after eligible 401 responses. Refresh uses an HttpOnly cookie; the browser JavaScript cannot read the refresh secret. A route guard protects profile, artist, and admin screens and checks required roles.

### 5.6 Visual and accessibility foundation

Tailwind utility classes and shared styles provide the visual system. Buttons use accessible labels for player actions, forms have labels, and loading/error notices expose status or alert roles. A systematic cross-browser accessibility audit and automated browser suite have not been completed.

<div style="page-break-after: always;"></div>

## 6. Backend Modules and Responsibilities

| Module | Current responsibility |
|---|---|
| `identity` | Registration, login, refresh/logout, profile/preferences, password changes and reset flow |
| `catalog` | Public song listing, search, song details, artist/song/license relationships |
| `artist` | Artist submission API and submission orchestration |
| `license` | Rights metadata and streaming/download permissions |
| `streaming` | Playability checks, external redirects, local byte-range delivery |
| `upload` | MP3 validation and local storage; optional S3-backed profile images |
| `moderation` | Pending review queue, approval, rejection, reviewer metadata |
| `common` | API envelope, exception handling, JWT/security, CORS and shared configuration |

### 6.1 Identity and account operations

Public registration validates usernames, email, and password and always issues the ordinary `USER` role. Authentication issues a short-lived access JWT and an opaque refresh token. Refresh-token hashes are stored server-side and tokens rotate on refresh. Logout revokes the refresh session. The account model also holds status, display name, profile image key, and listening preferences.

Password reset uses one-time tokens whose hashes are stored in the database. Email delivery is optional and disabled by default; working SMTP configuration is required to send reset links. Profile image upload is also optional and requires S3-compatible settings. These optional features should return clear service/configuration errors if not enabled.

### 6.2 Catalog and license rules

The catalog endpoint supports pagination and title/artist search. Public song queries filter out deleted or non-approved songs and require a streaming-enabled license whose effective date has passed and expiry has not passed. A song details endpoint uses comparable eligibility rules.

The current database seeds three public-domain examples. Every catalog song includes attribution and a proof URL. Local artist uploads have their own rights declaration, rights-holder field, HTTPS evidence URL, and license type.

### 6.3 Artist submission

The artist upload endpoint accepts a multipart `metadata` JSON part and an MP3 `file` part. Required metadata includes song title, artist/performer name, genre, language, license declaration, rights holder, attribution, HTTPS proof URL, and an explicit rights confirmation.

Audio validation rejects empty files, files over the configured size, incompatible declared MIME types, and files lacking an apparent MP3 frame. Successful submissions create a song in `PENDING` state and a corresponding pending moderation record. A creator’s initial artist profile is created on the first successful upload.

### 6.4 Moderation

An administrator reviews the queue and can approve or reject a pending submission. Approval also rechecks that streaming is allowed and the license is currently effective. Rejection requires a reason. The song and submission states change together; only approved songs are included in the public catalog.

<div style="page-break-after: always;"></div>

## 7. Data Model and Persistence

PostgreSQL is the source of truth for application accounts and music metadata. Two Flyway migrations provide the current implemented schema.

### 7.1 Identity tables

`users` stores UUID, normalized identity fields, BCrypt password hash, role, display name, optional profile image key, account status, and timestamps. Case-insensitive unique indexes enforce username and email uniqueness. `listening_preferences` is one-to-one with the user and stores preferred genre/language arrays, optional daily limit, and reminder preference.

`refresh_tokens` stores a unique hash, user reference, expiry, revocation time, and rotation linkage. `password_reset_tokens` stores a user reference, unique token hash, expiry, and consumption timestamp. Raw refresh and reset tokens are not intended to be stored in PostgreSQL.

### 7.2 Catalog tables

`artists` may reference a Svara user or represent a curated performer without a user account. `songs` reference an artist and contain title, genre, language, optional duration, status, deletion timestamp, and audio source. A check constraint ensures exactly one source: an internal storage key or external audio URL.

`music_licenses` stores one license record per song in the current schema, including license type, rights holder, attribution text, proof URL, streaming/download flags, effective/expiry timestamps, and optional reviewer details.

`artist_submissions` links an artist and song, records pending/approved/rejected status, admin remarks, submission/review timestamps, reviewer, and optimistic version. Unique constraints prevent duplicate submission records for the same song. Foreign keys and indexes support ownership and moderation queries.

### 7.3 Migrations and seeded data

`V1__identity_and_profile.sql` creates the user, preference, refresh-token, and reset-token schema. `V2__licensed_catalog_and_submissions.sql` creates artist, song, license, and submission tables and seeds three curated recordings. Deployed migrations should be treated as immutable; schema updates should be new versioned migration files.

### 7.4 Implemented vs planned persistence

There are no implemented tables for playlists, favorites, albums, downloads, search history, or listening history in the current migrations. These appear in database design documents as target models only. They require new migration files and corresponding APIs/services before they can be used.

### 7.5 Storage durability

Docker Compose mounts a named PostgreSQL volume and a named audio-data volume. Local container restarts and rebuilds therefore preserve their respective data unless the volumes are removed. A public host may have different filesystem semantics. If local audio is stored on an ephemeral deployment filesystem, uploaded files can disappear at restart, spin-down, or redeploy. The current project has not yet implemented R2/S3-backed audio storage.

<div style="page-break-after: always;"></div>

## 8. API and Main Workflows

### 8.1 API conventions

All implemented endpoints use `/api/v1`. Responses use a common envelope with `success`, `data`, `error`, and `timestamp`. Error responses include a stable code, human-readable message, and optional details. UUIDs identify resources; timestamps are ISO-8601 UTC. Pagination uses page number, size, totals, and page count.

### 8.2 Implemented endpoint summary

| Method and path | Access | Purpose |
|---|---|---|
| `POST /auth/register` | Public | Create ordinary user account |
| `POST /auth/login` | Public | Authenticate |
| `POST /auth/refresh` | Refresh cookie | Rotate refresh token and issue access token |
| `POST /auth/logout` | Public/cookie optional | Revoke refresh session |
| `GET /users/me` | Authenticated | Read profile |
| `PATCH /users/me` | Authenticated | Update display name |
| `PUT /users/me/preferences` | Authenticated | Update listening preferences |
| `GET /songs` | Public | Page approved, streamable songs |
| `GET /songs/{id}` | Public | Read song details |
| `GET /stream/{songId}` | Public | Redirect curated audio or range-stream approved local audio |
| `POST /artist/songs` | `ARTIST` | Upload file and submit rights metadata |
| `GET /artist/submissions` | `ARTIST` | Read own submission states |
| `GET /artist/profile` | `ARTIST` | Read artist profile |
| `GET /admin/submissions` | `ADMIN` | List pending submissions |
| `PATCH /admin/submissions/{id}/approve` | `ADMIN` | Approve pending submission |
| `PATCH /admin/submissions/{id}/reject` | `ADMIN` | Reject with required remarks |

Other implemented account APIs include password changes, password reset requests/consumption, and optional profile-image upload. Details and request shapes are in `docs/api-design.md`.

### 8.3 Artist-to-public lifecycle

1. A trusted operator promotes an account to `ARTIST`.
2. The artist signs in and selects the upload page.
3. The browser submits the MP3 plus rights metadata.
4. The backend validates file properties and stores the file outside the public web root.
5. In a transaction, backend creates or reuses the artist profile, creates a pending song, persists the license and pending moderation record.
6. An `ADMIN` inspects the evidence and accepts or rejects the submission.
7. Approval changes both song and review state and records reviewer/time.
8. Public catalog and streaming checks allow the approved song only while its license remains streamable.

Upload acceptance means queued for review; it does not mean published.

<div style="page-break-after: always;"></div>

## 9. Security, Rights, and Privacy

### 9.1 Authentication controls

Passwords are hashed with BCrypt. Access uses signed JWT bearer tokens. Refresh credentials are opaque, stored hashed in the backend, rotated on refresh, and delivered in an HttpOnly, SameSite cookie. The frontend keeps the access token in memory rather than persistent local storage. Production deployments should use HTTPS and set `AUTH_COOKIE_SECURE=true`.

### 9.2 Authorization

Spring Security allows public reads for the catalog and stream routes. Artist endpoints require the `ARTIST` role; administrator endpoints require `ADMIN`. Registration does not accept a role choice. Role promotion is deliberately an operational/database responsibility and must be restricted to trusted administrators.

Artist ownership is associated with the authenticated user. Submission and status listing operate on that user’s artist profile, not a client-supplied owner ID. The review service only permits pending items to transition, and uses the authenticated administrator as reviewer.

### 9.3 Rights and content safeguards

The product’s core safeguard is that an uploaded track does not become public automatically. The artist must state the rights basis and provide evidence; a reviewer must inspect the submission. Streaming checks approval and the current license state again, rather than assuming old approval overrides expired or revoked permissions.

This workflow is a software control, not a legal determination. Operators remain responsible for verifying rights, responding to takedown requests, and retaining appropriate audit evidence. The application currently does not implement a full takedown/audit subsystem.

### 9.4 File and credential controls

Artist uploads are MP3-only and limited by a configurable 50,000,000-byte default. Audio files are stored locally for development or in a private Supabase Storage bucket for production; approved tracks are streamed through the backend and are not directly web-served. Production deployments must not expose raw object-storage credentials to the browser.

### 9.5 Security work still needed

Before public production use, prioritize rate limiting for login, registration, password-reset and upload endpoints; abuse monitoring; verified email/account recovery; security event auditing; safer role-administration procedures; storage scanning and cleanup; production secrets management; database TLS/backups; and an explicit takedown/retention policy. The free hosting path discussed for demos is not a production security or durability guarantee.

### 9.6 Privacy

The current app collects account identity and preferences but has not implemented listening-history tracking, analytics policy UI, consent management, account deletion, or a full privacy/export workflow. These should be established before collecting additional behavioral data.

<div style="page-break-after: always;"></div>

## 10. Verification and Operational Status

### 10.1 Tests and builds observed during development

The following validations were run in the current development process:

- Frontend tests: **2 test files, 4 tests passed**.
- Frontend production build: **passed** with Vite.
- Artist submission regression test: **1 test passed** after fixing persistence of the license entity associated with a new song.
- Streaming controller tests: **4 tests passed**, including MVC asynchronous streaming.
- Runtime API checks: backend health returned `UP`; public song catalog returned the three seeded tracks; frontend returned HTTP 200.
- Runtime audio checks: byte-range requests for two approved locally uploaded tracks returned HTTP 206 with the requested 1,024 bytes.

These are targeted results, not a claim that every possible browser, integration, or production scenario has been covered. A full production environment acceptance test, CI pipeline, load test, and cross-browser suite are not documented as completed.

### 10.2 Local run model

The documented baseline is Node.js 20+, Java 21+, Maven, and Docker. Docker Compose is the easiest complete local environment:

```powershell
Set-Location 'C:\path\to\Music-Player'
docker compose up --build
```

The frontend is exposed at `http://localhost:5173`, backend at `http://localhost:8080`, and PostgreSQL on port 5432. Backend health is available at `/api/v1/health`, readiness at `/actuator/health/readiness`, and Swagger UI at `/swagger-ui.html`.

To keep local data between stops, stop the stack without removing named volumes. `docker compose down -v` deletes the database and audio volumes and should be used only when intentionally clearing all local data.

### 10.3 Current local runtime

At the point of the earlier development checks, PostgreSQL, backend, and frontend containers were running. The upload and streaming code paths were exercised against the local Compose deployment. External links for curated music still depend on the third-party source remaining reachable.

### 10.4 Observability limitations

The backend exposes health information and logs unhandled API errors. More complete production observability—request correlation IDs, metrics, tracing, storage health checks, dashboards, alerting, and moderation audit events—remains a recommendation rather than a completed capability.

<div style="page-break-after: always;"></div>

## 11. Deployment Options and Constraints

### 11.1 Demo-oriented no-cost topology

A possible no-cost demonstration topology is a static React host such as Vercel, a free-tier Docker-capable API host such as Render, and a free managed PostgreSQL provider such as Neon. Exact availability, limits, and eligibility change over time and should be confirmed in provider documentation and account dashboards.

Typical deployment sequence:

1. Push the repository to a private or public Git repository without committing `.env` or credentials.
2. Deploy `frontend` as a static Vite project with `npm run build` and `dist` output.
3. Set `VITE_API_BASE_URL` to the deployed backend’s `/api/v1` URL.
4. Deploy the backend using the repository’s backend Dockerfile/build context or an equivalent Java 21 build.
5. Provision a managed PostgreSQL database and configure JDBC URL, username, and password, including provider-required TLS parameters.
6. Set a fresh Base64-encoded `JWT_SECRET`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS` matching the exact frontend origin, and optional mail settings.
7. Validate health, login/session refresh, catalog, upload/review, and playback before sharing the demo.

### 11.2 Free-tier trade-offs

Free backend instances may sleep when idle and take time to wake. Database free tiers may have storage, compute, connection, backup, or lifecycle limits. Free hosts can change policies. A dormant or throttled service can make first page load or login appear slow.

Most important for Svara: a free backend filesystem may be ephemeral. If artist audio is configured to use local disk storage, uploads can disappear after service restart, redeploy, or spin-down on some platforms. Production deployments should configure the Supabase audio storage provider; a database can otherwise preserve metadata after the audio object has been lost.

### 11.3 Production media storage is a prerequisite

The backend supports a private Supabase Storage bucket through Supabase's S3-compatible API for artist audio. Production still requires setting the backend storage provider and credentials, creating the private bucket, monitoring free-tier limits, and maintaining recovery and retention procedures. Storage credentials stay on the backend; playback is streamed through the API after approval and license checks.

### 11.4 Production checklist

- HTTPS for frontend and API; secure refresh cookie enabled.
- Explicit CORS origin list (no broad wildcard with credentials).
- Managed database backups and tested restoration.
- Durable private audio object storage and access control.
- Real email provider if password reset is exposed.
- Secrets stored in provider secret settings and rotated appropriately.
- Rate limits, upload abuse controls, alerts and access logs.
- Rights/takedown handling and content-retention policy.
- Build and regression tests in CI; documented rollback procedure.

<div style="page-break-after: always;"></div>

## 12. Current Limitations, Risks, and Recommendations

### 12.1 Functional limitations

The application currently does not deliver full product scope. Playlists, favorites, downloads, listening history, trending and recommendations, albums, artist detail pages, wellness controls, offline behavior, and synchronized listening are not implemented end-to-end. Several nav destinations may display placeholders. There is no artist dashboard with edit/withdraw operations, artwork management, or published-track management.

### 12.2 Media pipeline gaps

Upload checks size, declared MIME where supplied, and an apparent MPEG audio frame; it is not a complete media-safety pipeline. The backend does not currently describe implementing transcoding, duration extraction, malware scanning, content fingerprinting, or robust rejected-file lifecycle cleanup. The browser player depends on the source stream being reachable and decodable.

### 12.3 Operational risks

The biggest immediate deployment risk is the local audio filesystem in a public/free deployment. Next are operator-controlled role provisioning, manual rights review capacity, absence of automated rate limiting, limited auditability, optional integrations that are off by default, and external host dependency for the seeded catalog.

### 12.4 Prioritized next steps

**Priority 1 — durable audio:** Extract an audio storage boundary and implement an R2/S3 adapter for private submissions and approved playback. Preserve the existing local adapter for development and tests. Add storage tests for cleanup, missing objects, range behavior or signed URLs, and authorization.

**Priority 2 — operational controls:** Add rate limits, audit events for role changes and content review, account verification/recovery strategy, moderation guidance, backup/restore drills, and structured monitoring. Document how to respond to rights complaints.

**Priority 3 — media quality and creator UX:** Add actual audio duration extraction, better upload progress and error reporting, submission details and rejection feedback, edit/withdraw before review, artwork, and a creator status dashboard.

**Priority 4 — listener features:** Implement persisted favorites and playlists first, then listening history with clear privacy controls. Add discovery only when the underlying data and licensing filters are reliable.

**Priority 5 — release maturity:** Add CI, automated browser tests, accessibility checks, dependency updates, load tests for streams, release/rollback instructions, and deployment-specific configuration validation.

### 12.5 Suggested completion criteria

The music submission milestone can be considered production-ready only when approved assets are durable, unauthorized assets remain private, administrator actions are auditable, current licensing is enforced during playback, errors are actionable, recovery is tested, and storage/database backups have a verified restore path.

<div style="page-break-after: always;"></div>

## 13. Conclusion and Reference Documents

Svara establishes a useful full-stack foundation for a rights-conscious independent music platform. Its strongest implemented workflow is deliberately conservative: public registration grants no elevated role; artists submit a recording with rights information; administrators review the evidence; and catalog and stream access require approval and an active streaming license. The project is organized so that identity, catalog, licensing, upload, streaming, and moderation concerns can evolve independently while remaining in one deployable backend.

The current repository is best described as a locally runnable MVP foundation and demonstration, rather than a complete music service. It has real functioning paths for account handling, public catalog browsing, browser playback, private uploads, and admin review. It does not yet provide many of the broader features in the roadmap, and local-disk audio storage is not a safe persistence strategy for a public cloud deployment unless the host explicitly provides durable storage.

The most important next engineering step is durable object storage for audio, followed by operational and rights-management controls. After those foundations, library features and creator workflow improvements can be added in small tested increments.

### Reference documents

- [README.md](../README.md) — prerequisites, local startup, configuration, artist/admin provisioning, and catalog notes.
- [Architecture](architecture.md) — module boundaries, security model, storage, and production architecture.
- [API design](api-design.md) — implemented endpoints, access levels, request shapes, and planned APIs.
- [Database design](database-design.md) — implemented schema and future persistence models.
- [Development roadmap](development-roadmap.md) — milestones and planned work.
- [Project structure](project-structure.md) — repository organization and implemented-versus-planned module layout.

### Appendix: useful local checks

```powershell
# Start the full local stack
docker compose up --build

# Check API health
curl.exe http://localhost:8080/api/v1/health

# List public catalog tracks
curl.exe http://localhost:8080/api/v1/songs

# Run frontend tests and build
Set-Location frontend
npm test
npm run build

# Stop services (preserves named volumes)
docker compose down
```

Do not share `.env` contents, JWT secrets, database credentials, SMTP credentials, or object-storage secrets in reports, screenshots, issue trackers, or public repositories.
