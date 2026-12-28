# Svara Architecture

## 1. Architectural Goals

Svara is a free, legally accessible music streaming platform for a React frontend and a Java Spring Boot backend. The system is designed as a modular monolith:

- One deployable backend with strongly separated modules.
- PostgreSQL as the system of record.
- S3-compatible object storage for audio, artwork, and profile images.
- JWT access authentication, with server-side rotating refresh-token and password-reset handling.
- HTTP range-based audio delivery.
- Incremental delivery in milestone-sized slices.

Microservices are not planned. They would add operational and data-consistency costs without a current requirement.

## 2. System Context

```text
Browser / Mobile Browser
        |
        | HTTPS
        v
React SPA + HTML5 Audio
        |
        | REST /api/v1
        v
Spring Boot Modular Monolith
        |
        +-- PostgreSQL (users, metadata, licensing, history)
        +-- Object Storage (audio, artwork, images)
        +-- Optional Redis (rate limiting / caching)
        +-- CDN (approved audio and public images)
```

Third-party services requiring credentials or separate configuration:

- Managed PostgreSQL provider.
- Cloudflare R2 or an S3-compatible provider.
- CDN or public custom audio domain, if used.
- Transactional email provider for password reset.
- Frontend and backend hosting providers.
- DNS/TLS provider.
- Monitoring and error-reporting provider, if selected.

No external music API is assumed. Music enters Svara only through uploads or a separately reviewed distribution integration.

## 3. Frontend Architecture

Use React + Vite, JavaScript or TypeScript, Tailwind CSS, React Router, Axios, and Zustand or Context API.

Recommended frontend modules:

- `auth`: login, registration, password reset, session state.
- `catalog`: song, album, artist, and discovery views.
- `player`: persistent player, queue, repeat, shuffle, progress, and volume.
- `library`: favorites, playlists, downloads.
- `artist`: profile and upload dashboard.
- `admin`: submissions and moderation.
- `wellness`: mood-based content and responsible listening controls.
- `shared`: API client, storage keys, components, hooks, and error handling.

The player state and queue should remain mounted outside route components. Track metadata and playback state must be separate from audio source availability.

## 4. Backend Module Architecture

The Spring Boot application is one process with package/module boundaries:

| Module | Responsibility |
|---|---|
| Identity | Registration, login, refresh, logout, password reset, profile, roles |
| Artist | Artist profile, ownership, submissions, dashboard |
| Catalog | Songs, albums, artists, discovery metadata, filtering |
| Streaming | Playback authorization, range proxy or signed URL, listening events |
| License | Rights declarations, proof, validity, download policy |
| Playlist | User playlists, ordering, privacy |
| Social Library | Favorites and private user library |
| History | Listening history and responsible listening summaries |
| Moderation | Submission review, approval, rejection, takedown |
| Upload | Storage presigned uploads, validation, metadata workflow |
| Wellness | Wellness categories and optional listening preferences |

Modules communicate through application services and interfaces, not direct database access across module boundaries. A `Song` status must be explicitly approved for public catalog visibility.

## 5. Authentication and Authorization

### Implemented access and refresh tokens

- Passwords use BCrypt and registration assigns only the `USER` role.
- The backend issues short-lived JWT access tokens; the frontend stores them in memory and does not persist them in localStorage.
- Refresh tokens are opaque, stored as SHA-256 hashes in PostgreSQL, rotated on refresh, and revoked on logout.
- The refresh token is delivered in an HttpOnly, SameSite=Strict cookie scoped to `/api/v1/auth`. Production deployments must set `AUTH_COOKIE_SECURE=true` and use HTTPS.
- CORS allows configured frontend origins and credentials for the refresh-cookie flow.
- Authenticated requests validate the JWT and load the active account and role.

The PRD does not require social login. It is not part of the MVP.

### Roles

- `USER`: normal catalog, library, playlist, and profile operations.
- `ARTIST`: artist profile and own song submissions.
- `ADMIN`: moderation and platform administration.

Spring Security restricts artist submission APIs to `ARTIST` and moderation APIs to `ADMIN`; upload ownership is bound to the authenticated artist profile in service code.

### Implemented password reset

Password reset uses one-time random tokens whose SHA-256 hashes are stored server-side. Delivery is provider-neutral SMTP and is disabled by default; `MAIL_ENABLED` and SMTP credentials must be configured. Responses use generic account-existence wording. Rate limiting is a production-hardening item and is not implemented yet.

### Optional profile image storage

Profile images are accepted only when S3-compatible storage is configured. The current endpoint accepts JPEG/PNG, validates image content and configured size, stores the object through the S3 API, and returns a public asset URL. The provider endpoint, bucket, credentials, and public base URL are environment configuration; no storage credentials are sent to the browser.

## 6. Audio Streaming Architecture

The backend enforces that a song is approved, not expired, and has streaming rights before returning a playback source.

Delivery is selected by the catalog record:

1. **Curated public-domain starter tracks:** the API redirects to the verified Wikimedia Commons source. The Commons host serves the bytes and handles HTTP range requests.
2. **Artist uploads (development):** MP3s remain private until approval; the backend serves approved files with `206 Partial Content` for valid single byte ranges and `416 Range Not Satisfiable` for invalid ranges.

Production audio can use a private Supabase Storage bucket through its S3-compatible API. The backend streams approved objects after rechecking catalog and license status; staging files are not directly exposed before review.

Implementation rules:

- Never return raw private storage credentials.
- Return `206 Partial Content` for valid local-file range requests.
- Return `416 Range Not Satisfiable` for invalid ranges.
- Set appropriate `Accept-Ranges`, `Content-Type`, `Content-Length`, `Cache-Control`, and `ETag` headers.
- Do not stream unapproved tracks.
- Revalidate license state on playback-source creation, not only at upload.
- Store the canonical object key or curated HTTPS source and content type in `Song`.
- Support MP3 and one additional approved format only after encoding and validation requirements are defined.

The frontend HTML5 Audio element uses range support from the source host or backend. Listening-history writes and progress deduplication remain planned.

## 7. Storage Architecture

Use a private Supabase Storage bucket (S3-compatible) for production artist audio:

- Backend-only S3 credentials; never expose storage credentials to the browser.
- Keep artist uploads private until moderation approves the submission.
- Stream approved objects through the API so catalog and license checks still apply.
- Public or CDN-backed artwork bucket.
- Private staging area for artist uploads.
- Optional public profile-image bucket.

For local development, artist MP3 files are written to `AUDIO_STORAGE_PATH` outside the web root. Docker Compose persists them in a named volume. Set `AUDIO_STORAGE_PROVIDER=supabase` in production and configure the Supabase S3 endpoint, region, bucket, and generated server-side access keys.

The upload path accepts MP3 files up to 50,000,000 bytes by default (within Supabase Free's maximum per-file limit) and checks for an MPEG audio frame header. Before production, define:

- Maximum audio duration and whether transcoding is required.
- Maximum image size and dimensions.
- Malware scanning and transcoding process.
- Whether uploaded originals remain stored.
- Retention period and cleanup for rejected or deleted submissions.

For MVP uploads, use server-side multipart upload. If large-file reliability becomes a problem, add presigned multipart uploads after the upload and moderation flow is stable.

## 8. Licensing Model

Every public or playable track requires a license record. A license can permit streaming, downloading, or neither.

The license decision must evaluate:

- Rights holder.
- License type.
- Proof URL or uploaded evidence.
- Streaming permission.
- Download permission.
- Attribution text.
- Optional expiry date.
- Territory and other restrictions, if later required.

Artist declarations are evidence but are not an automatic publication grant. Admin approval and a rights-verification workflow remain mandatory.

Offline downloads are unavailable unless `downloadAllowed=true`, the license is currently valid, and the asset is included in the client download allowlist.

Copyright and public-domain claims require an auditable review. This architecture does not determine legal validity.

## 9. Database and Consistency

PostgreSQL is the source of truth for metadata and authorization. Object storage is not queried as a catalog source.

Transaction boundaries:

- User registration and profile creation.
- Playlist mutations.
- Artist submission and initial moderation state.
- Favorite toggling.
- Listening-history writes.
- License changes and publication status changes.

Use optimistic locking or conditional updates where concurrent playlist ordering or submission-state changes are possible. Define foreign keys and unique constraints for ownership, favorites, and playlist positions.

Detailed entities and indexes are in `database-design.md`.

## 10. API and Error Handling

All REST APIs use `/api/v1`, JSON, and RFC 7807-style problem responses.

Common fields:

```json
{
  "type": "https://api.svara.example/problems/validation",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "code": "VALIDATION_ERROR",
  "errors": []
}
```

Rules:

- Version the API at the URL prefix.
- Validate all DTO fields with Jakarta Bean Validation.
- Return `401` for missing or invalid authentication and `403` for valid authentication lacking authority.
- Never expose stack traces or internal storage paths.
- Use pagination for catalog and history collections.
- Use idempotent operations where practical.
- Add `traceId`/correlation ID for logs.
- Return `409` for ownership or state conflicts.
- Return `429` for rate-limited operations.

API details are in `api-design.md`.

## 11. Caching and Performance

Caching is optional for MVP and can use Redis or provider caches:

- Public catalog metadata.
- Trending/recent/recommended listings.
- Artist details.
- Signed URL or CDN metadata with a shorter TTL than the signature.

Do not cache personalized response bodies across users. Do not cache authorization decisions with stale license state.

Database requirements:

- Pagination and indexed filter columns.
- Join fetch or projection queries for list endpoints.
- No whole-file loading in stream paths.
- Listening-history writes batched or rate-limited if volume grows.

## 12. Deployment

```text
GitHub
  |
  +-- GitHub Actions
        +-- test
        +-- build frontend
        +-- build backend image/JAR
        +-- deploy preview/production

Vercel or Cloudflare Pages -> React SPA
Backend host (Render, Railway, or VPS) -> Docker/JAR
Managed PostgreSQL
Cloudflare R2 / S3
```

Environment groups:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_ISSUER`, `JWT_ACCESS_TTL`, `JWT_SECRET`
- `REFRESH_TOKEN_SECRET`
- `STORAGE_*` credentials and bucket names
- `PUBLIC_ASSET_BASE_URL`
- `MAIL_*`
- `CORS_ALLOWED_ORIGINS`

Never commit secrets. Production should use HTTPS, database TLS, secret managers or platform secret settings, and database backups.

## 13. Observability and Operations

Minimum MVP operations:

- Structured application logs.
- Health checks for liveness/readiness.
- Database migration status.
- Storage health checks.
- Basic metrics for requests, stream failures, and latency.
- Audit events for approvals, rejections, takedowns, role changes, and license changes.
- Log correlation IDs.
- Backup and restore verification.

Before public launch, define alert thresholds for failed streams, database availability, storage availability, and elevated 5xx/429 rates.

## 14. Remaining Decisions Before Production

The current development choices are:

1. Password reset uses configured SMTP; it is disabled by default.
2. The SPA keeps access tokens in memory and refreshes through an HttpOnly cookie.
3. Artist upload accepts MP3 up to 50,000,000 bytes and defaults to local development storage; configure Supabase storage for production.
4. Curated Commons audio redirects to the source; approved artist uploads are streamed with HTTP ranges.

Production decisions still needed include:

- S3/R2 private staging and approved-object delivery, including CDN/custom-domain configuration.
- Maximum audio duration, transcoding, malware scanning, rejected-file retention, and cleanup.
- Rights verification responsibility and audit/legal review procedures.
- Offline download format and device-storage behavior.
- Recommendation rules for an MVP that is not an advanced AI algorithm.
- Whether published content removal is soft-delete or permanent.

## 15. Planned Features vs. Implemented Features

Implemented in the current music milestone:

- Public paginated catalog with title/artist search.
- Three curated public-domain recordings with source, rights-holder, and attribution metadata.
- Persistent HTML5 player with play/pause, seek, volume, previous/next, and a queue.
- MP3 artist submission with mandatory rights declaration and evidence, private staging, ARTIST authorization, and ADMIN approval/rejection.
- License-checked stream creation and byte-range delivery for local approved uploads.

Still planned:

- Offline download synchronization.
- Mood and wellness recommendations.
- Traditional music enhancement fields.
- Optional Redis caching.
- CDN delivery.
- PWA/service worker support.
- Collaborative and synchronized listening features.
- AI/recommendation engines.

