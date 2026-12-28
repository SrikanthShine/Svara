# Svara Database Design

## Implementation Status

Flyway migrations `V1__identity_and_profile.sql` and `V2__licensed_catalog_and_submissions.sql` create the identity/profile schema, licensed catalog, artist submissions, and a small set of reviewed public-domain starter tracks. Playlists, favorites, listening history, and albums remain planned.

## 1. Database Principles

- PostgreSQL is the system of record.
- Use Flyway or Liquibase for schema migrations.
- Use UUID primary keys for public-facing resources.
- Store timestamps in UTC.
- Use `ON DELETE` rules that preserve auditability or block accidental deletion.
- Keep storage keys outside public URLs.
- Index fields used for search, filtering, ordering, and ownership checks.
- Use soft deletion for published artist and catalog content unless legal/takedown policy requires physical removal.

## 2. Core Entities

### `users`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| username | varchar(50) | Unique |
| email | varchar(255) | Unique, normalized |
| password_hash | varchar(255) | BCrypt |
| role | enum | `USER`, `ARTIST`, `ADMIN` |
| display_name | varchar(100) | Nullable |
| profile_image_key | varchar(512) | Nullable |
| status | enum | ACTIVE, DISABLED |
| created_at | timestamptz | Required |
| updated_at | timestamptz | Required |

The implemented migration constrains roles to `USER`, `ARTIST`, or `ADMIN`, defaults new accounts to `USER`, and constrains status to `ACTIVE` or `DISABLED`. Case-insensitive unique indexes enforce normalized username and email uniqueness.

### `artists`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| user_id | UUID | Nullable/unique for curated performer profiles; references `users.id` for Svara artists |
| artist_name | varchar(150) | Required |
| biography | text | Nullable |
| verified | boolean | Admin-controlled |
| created_at | timestamptz | Required |
| updated_at | timestamptz | Required |

### `albums`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| artist_id | UUID | References `artists.id` |
| title | varchar(200) | Required |
| cover_image_key | varchar(512) | Nullable |
| release_date | date | Nullable |
| created_at | timestamptz | Required |

### `songs`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| title | varchar(200) | Required |
| artist_id | UUID | Required artist owner |
| genre | varchar(100) | Required |
| language | varchar(100) | Required |
| duration_seconds | integer | Nullable until audio metadata is known; otherwise positive |
| audio_storage_key | varchar(512) | Unique; set for private artist uploads |
| external_audio_url | varchar(2048) | HTTPS source for curated public-domain recordings; exactly one audio source is set |
| status | enum | DRAFT, PENDING, APPROVED, REJECTED, REMOVED |
| deleted_at | timestamptz | Nullable |
| created_at | timestamptz | Required |
| updated_at | timestamptz | Required |

The V2 check constraint requires exactly one of `audio_storage_key` and `external_audio_url`. Artist uploads are MP3 files kept private until approval. Local development storage is configurable and Docker Compose persists it in a named volume; production can use a private Supabase Storage bucket through its S3-compatible API.

Albums, artwork, play counts, lyrics, descriptions, and traditional-music fields remain future schema additions.

Indexes:

- `songs(status, created_at DESC)`
- `songs(status, play_count DESC)`
- `songs(artist_id, status)`
- `songs(language, genre)`
- Full-text or trigram search index on title and metadata later; MVP may start with `pg_trgm`.

### `music_licenses`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| song_id | UUID | Unique for one active license per version |
| license_type | varchar(100) | Required |
| rights_holder | varchar(255) | Required |
| attribution_text | text | Required |
| proof_url | varchar(1024) | Required evidence/source location |
| streaming_allowed | boolean | Required |
| download_allowed | boolean | Required |
| effective_at | timestamptz | Required |
| expiry_at | timestamptz | Nullable |
| reviewed_by | UUID | References `users.id`, nullable |
| reviewed_at | timestamptz | Nullable |
| version | bigint | Optimistic locking for concurrent moderation |

V2 currently enforces one license per song, records effective/expiry timestamps, and stores review attribution. `PUBLIC_DOMAIN`, `CC_BY`, `CC_BY_SA`, and `ARTIST_OWNED` are accepted license declarations. Uploaded tracks are not publicly visible until an admin approves the submission and license. Territory restrictions remain planned.

### `artist_submissions`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| artist_id | UUID | References `artists.id` |
| song_id | UUID | References `songs.id` |
| status | enum | PENDING, APPROVED, REJECTED |
| admin_remarks | text | Nullable |
| submitted_at | timestamptz | Required |
| reviewed_at | timestamptz | Nullable |
| reviewed_by | UUID | Nullable admin |

V2 enforces one submission per uploaded song. Only `PENDING` submissions can transition to `APPROVED` or `REJECTED`; rejections require administrator remarks.

Rejected audio remains private on local storage. Automated retention and deletion are not implemented yet.

## 3. Library and Discovery Entities

### `playlists`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| user_id | UUID | References `users.id` |
| name | varchar(150) | Required |
| description | text | Nullable |
| is_public | boolean | Default false |
| created_at | timestamptz | Required |
| updated_at | timestamptz | Required |

### `playlist_songs`

| Column | Type | Notes |
|---|---|---|
| playlist_id | UUID | Composite primary key |
| song_id | UUID | Composite primary key |
| position | integer | Required |

Constraints:

- Unique `(playlist_id, position)`.
- Unique `(playlist_id, song_id)`.

### `favorites`

Composite unique `(user_id, song_id)`.

### `listening_history`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| user_id | UUID | References `users.id` |
| song_id | UUID | References `songs.id` |
| played_at | timestamptz | Required |
| listened_duration_seconds | integer | Required |
| completed | boolean | Nullable |

Indexes:

- `(user_id, played_at DESC)`
- `(song_id, played_at DESC)`

### `listening_preferences`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| user_id | UUID | Unique |
| preferred_genres | JSONB | Nullable |
| preferred_languages | JSONB | Nullable |
| daily_listening_limit_seconds | integer | Nullable |
| reminders_enabled | boolean | Default false |
| created_at | timestamptz | Required |
| updated_at | timestamptz | Required |

The implemented V1 schema stores preferred genres/languages as JSONB, a nullable daily listening limit (positive integer), and a reminders flag. Break intervals and sleep timers remain future additions.

### `search_history`

Optional user search history with user ID, normalized query, and timestamp. It should have a retention policy and no sensitive personal-use leakage.

## 4. Authentication Entities

### `refresh_tokens`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| user_id | UUID | References `users.id` |
| token_hash | varchar(255) | Unique |
| expires_at | timestamptz | Required |
| revoked_at | timestamptz | Nullable |
| replaced_by_token_hash | varchar(255) | Nullable |
| created_at | timestamptz | Required |

V1 stores SHA-256 token hashes in a 64-character column and indexes `user_id` and `expires_at`. Refresh tokens are rotated, and the raw token is only sent to the browser in an HttpOnly cookie.

### `password_reset_tokens`

| Column | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| user_id | UUID | References `users.id` |
| token_hash | varchar(255) | Unique |
| expires_at | timestamptz | Required |
| used_at | timestamptz | Nullable |
| created_at | timestamptz | Required |

No raw reset or refresh tokens should be stored.

## 5. Relationships

```text
User 1 ─── 1 ListeningPreference
User 1 ─── many RefreshTokens
User 1 ─── many PasswordResetTokens

Planned:
User 1 ─── 1 Artist
User 1 ─── many Playlists
User 1 ─── many Favorites
User 1 ─── many ListeningHistory

Artist 1 ─── many Albums (planned)
Artist 1 ─── many Songs
Artist 1 ─── many ArtistSubmissions

Album 1 ─── many Songs
Song 1 ─── 1 MusicLicense
Song 1 ─── 1 Submission for artist uploads

Playlist many ─── many Songs (through PlaylistSong)
User many ─── many Songs (through Favorite)
```

## 6. Lifecycle and Moderation Rules

- Upload creates `DRAFT` song and no public catalog entry.
- Artist submission creates `PENDING` submission and sets song status `PENDING`.
- Approval validates current license and ownership, sets song `APPROVED`, and creates an audit record.
- Rejection sets `REJECTED` and stores admin remarks.
- Removed tracks become `REMOVED` and are excluded from public catalog and new streams.
- Admin takedowns must revoke active playback URLs or rely on short-lived signed URL expiry.

## 7. Data Migration and Backup

- Use migration scripts for every schema change.
- Never edit deployed migration versions.
- Add seed data only for development/test environments.
- Schedule database backups according to provider SLA.
- Test restore procedures before production launch.
- Encrypt backups and restrict database credentials.

