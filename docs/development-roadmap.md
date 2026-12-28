# Svara Development Roadmap

## 1. Roadmap Principles

- Implement from foundational slices outward.
- Keep each milestone independently runnable and testable.
- Landing-page polish comes after core functionality.
- Artist moderation precedes public uploads.
- Offline and wellness features follow stable streaming/licensing.
- The MVP should stop before advanced recommendation and PWA complexity.

## Milestone 0: Development Foundations

### Features

- Monorepo scaffolding.
- Health endpoint and environment configuration.
- PostgreSQL and migrations.
- Docker Compose for local development.
- CI building frontend and backend.

### Backend changes

- Spring Boot project.
- Flyway/Liquibase.
- Security baseline.
- Correlation IDs and problem responses.

### Frontend changes

- Vite application.
- Tailwind.
- React Router shell.
- Axios client and environment configuration.

### Database changes

- Migration baseline.
- Core migration setup.

### APIs

- `GET /api/v1/health`

### Dependencies

- Java 21, Maven, Node.js, PostgreSQL, Docker.

### Testing

- Backend context test.
- Frontend build smoke test.
- Health endpoint integration test.

### Definition of done

- A developer can start dependencies locally and run both applications.
- CI passes build and baseline tests.

## Milestone 1: Authentication and Profiles

**Status: Implemented in code; live database-backed API verification remains outstanding.** Backend and frontend tests pass. The local PostgreSQL-wire test server disconnected during Flyway startup, so the end-to-end definition of done has not yet been verified. SMTP delivery and S3-compatible image upload are optional integrations and are inactive until configured. Rate limiting and email verification remain deferred.

### Features

- Registration.
- Login/logout.
- Refresh.
- Password reset request flow.
- Current profile and profile update.
- Preferences.

### Backend changes

- Identity module.
- JWT/filter.
- Refresh token records.
- Password reset provider integration decision.
- Profile image validation/upload.

### Frontend changes

- Landing, login, register, profile routes.
- Auth state and protected-route guard.
- Password reset screens.

### Database changes

- Users.
- Refresh/password reset tokens.
- Listening preferences.

### APIs

- `/auth/*`, `/users/me`, `/users/me/profile-image`.

### Testing

- Password hashing.
- Invalid/expired/rotated token cases.
- Role and ownership access.
- Reset generic response behavior.

### Definition of done

- Registration and login work end-to-end.
- Protected APIs reject unauthenticated and unauthorized users.

## Milestone 2: Catalog and Public Song Details

**Status: Initial catalog slice implemented.** The current catalog includes three curated public-domain recordings, paginated listing, title/artist search, a song-details API, and rights metadata. Album and standalone artist detail pages remain planned.

### Features

- Seed approved catalog.
- Song and album detail pages.
- Artist detail page.
- Catalog pagination and filtering.

### Backend changes

- Catalog module.
- Public read projections.
- Song status/visibility rules.

### Frontend changes

- Home and explore pages.
- Song, album, artist details.

### Database changes

- Artists.
- Albums.
- Songs.
- Music licenses.

### APIs

- `/songs`, `/songs/{id}`, `/songs/recent`, `/artists/{id}`.

### Testing

- Unapproved/removed songs are not public.
- License expiry behavior.
- Pagination/filter correctness.

### Definition of done

- An approved licensed song is visible and discoverable.

## Milestone 3: Audio Streaming and Persistent Player

**Status: Initial playback slice implemented.** Play/pause, seek, volume, previous/next, persistent player, and single byte-range streaming for approved local uploads are available. Queue history events, repeat/shuffle, and listening-history APIs remain planned. Curated Commons files redirect to their source host, which serves ranges.

### Features

- Play/pause/seek/skip.
- Persistent bottom player.
- Queue, repeat, and shuffle.
- Progress and basic listening event.

### Backend changes

- Stream authorization.
- Signed URL or range proxy.
- Listening-history module.

### Frontend changes

- HTML5 Audio wrapper.
- Zustand/Context player store.
- Queue UI and keyboard controls.

### Database changes

- Listening history.
- Song play count mechanism.

### APIs

- `/stream/{songId}`, `/history`.

### Testing

- 206/range behavior or signed URL expiry.
- Unapproved/licensing denial.
- Queue, seek, repeat, and shuffle browser tests.
- Listening progress deduplication.

### Definition of done

- Streaming success and range behavior pass under normal network conditions.
- Player remains available while navigating.

## Milestone 4: Library and Playlists

### Features

- Favorites.
- Create, rename, delete playlists.
- Add/remove/reorder songs.
- Public/private playlists.
- Search history.

### Backend changes

- Playlist and favorite modules.
- Ownership checks.
- Ordered-position update transaction.

### Frontend changes

- Library, favorites, and playlist pages.

### Database changes

- Playlists.
- Playlist songs.
- Favorites.
- Optional search history.

### APIs

- `/favorites/*`, `/playlists/*`, `/songs/search`.

### Testing

- Cross-user authorization.
- Position uniqueness and reorder rollback.
- Public/private read behavior.

### Definition of done

- Playlist and favorites operations are persistent and ownership-safe.

## Milestone 5: Search and Discovery

### Features

- Partial/case-insensitive search.
- Search suggestions.
- Language/genre/year/mood/duration filters.
- Recent/trending/recommended collections.

### Backend changes

- Search indexes/query projections.
- Trending aggregation strategy.
- Deterministic fallback recommendations.

### Frontend changes

- Search results and filters.
- Discovery sections.

### Testing

- Search empty/partial/special-character cases.
- Filter combinations.
- Stable pagination.

### Definition of done

- Search and discovery return only public approved tracks.

## Milestone 6: Artist and Moderation Platform

**Status: Initial submission/review flow implemented.** ARTIST accounts can upload MP3s with a rights declaration and HTTPS evidence; files remain private until ADMIN approval. Local disk storage is for development, with Supabase Storage available for durable production audio. Artwork, edit/withdraw flows, storage scanning, and transcoding remain planned.

### Features

- Artist profile.
- Original music upload.
- Metadata and artwork.
- License declaration.
- Submission status.
- Admin approval/rejection.

### Backend changes

- Artist module.
- Upload validation.
- Moderation workflow and audit.
- Object-storage staging.

### Frontend changes

- Artist dashboard.
- Upload form.
- Admin submission queue.

### Database changes

- Artist and submission tables.
- License fields.
- Audit/moderation fields.

### APIs

- `/artist/*`, `/admin/submissions/*`, `/admin/songs/*`.

### Testing

- Ownership and role checks.
- Invalid file/MIME/size cases.
- Approval/rejection state transitions.
- License required before approval.
- Takedown behavior.

### Definition of done

- An artist can submit and an admin can publish only a validated, owned, licensed track.

## Milestone 7: Traditional Library and Responsible Listening

### Features

- Traditional and regional categories.
- Cultural metadata.
- Daily duration.
- Optional reminders/limits.
- Break notification and sleep timer.
- Responsible listening page.

### Backend changes

- Traditional metadata filters.
- Listening preference module.
- Summary API.

### Frontend changes

- Traditional library pages.
- Listening preferences.
- Headphone and break notices.

### Database changes

- Additional song cultural fields.
- Listening preferences.

### APIs

- `/history/daily-summary`, `/preferences/listening`, `/wellness/categories`.

### Testing

- Optional settings do not block playback.
- Time calculations in UTC/timezone boundaries.
- Wellness disclaimer visibility.

### Definition of done

- Traditional content and responsible-listening controls are functional and opt-in.

## Milestone 8: Offline Downloads

### Features

- Download only eligible tracks.
- Device storage status.
- Download/remove offline.
- Offline playback.

### Backend changes

- Download authorization and signed asset URL.
- License revalidation.

### Frontend changes

- Downloaded library.
- Storage usage UI.
- PWA or service worker decision.

### Database changes

- No mandatory server-side downloaded-file table.

### APIs

- `/songs/{id}/download`, `/downloads`.

### Testing

- Deny download for unlicensed and unapproved songs.
- Offline playback browser/PWA tests.
- Expired signed URL and storage cleanup.

### Definition of done

- Only explicitly downloadable tracks work offline.

## Milestone 9: Wellness

### Features

- Relaxation, meditation, sleep, focus, and nature categories.
- Mood-based suggestions.
- Guided breathing sessions.
- Sleep timer and daily suggestions.

### Database changes

- Optional mood/category metadata.

### Testing

- Disclaimer is displayed.
- Suggestions contain only approved tracks.
- Mood filters and timer behavior.

### Definition of done

- Wellness content is accurate, optional, and clearly non-clinical.

## Milestone 10: Production Hardening

### Features

- CDN delivery.
- Optional Redis caching.
- Monitoring.
- Security review.
- Backup restore test.
- Deployment and release automation.

### Backend changes

- Migration-safe configuration.
- Rate limiting.
- Caching.
- Metrics and health checks.
- Auditing.

### Frontend changes

- Lazy loading and bundle optimization.
- Offline/network failure UX.
- Accessibility pass.

### Database changes

- Production indexes.
- Backup and retention policy.

### Testing

- Load testing stream metadata and catalog.
- Range/signed URL failure tests.
- CI/CD release rollback test.
- Security dependency and configuration scan.
- Accessibility tests.

### Definition of done

- MVP acceptance criteria pass on public HTTPS deployments.

## 2. MVP Exit Criteria

The MVP is complete when all PRD acceptance criteria are met, including public access, licensed playback, playlist/favorite/history behavior, artist submission, admin moderation, mobile responsiveness, and protected APIs.

