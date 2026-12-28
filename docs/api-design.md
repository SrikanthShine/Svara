# Svara API Design

## 1. Conventions

- Base path: `/api/v1`
- JSON request/response bodies.
- Standard HTTP status codes.
- Cursor or page-number pagination for list endpoints.
- ISO-8601 timestamps in UTC.
- UUID resource identifiers.
- JWT bearer access tokens: `Authorization: Bearer <token>`.
- CORS restricted to configured frontend origins.
- Current endpoints return an `ApiResponse` envelope: `{ "success": true, "data": ..., "error": null, "timestamp": "..." }`. Errors use the same envelope with `success: false` and an `error` containing `code`, `message`, and `details`.

## 2. Implemented Authentication and Profile APIs

These are the APIs implemented in the current milestone. Endpoints not listed here are planned and are not available yet.

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/auth/register` | Public | Register a USER account |
| POST | `/auth/login` | Public | Authenticate and create a refresh session |
| POST | `/auth/refresh` | Public, refresh cookie required | Rotate refresh token and issue an access token |
| POST | `/auth/logout` | Public, refresh cookie optional | Revoke the refresh session and clear its cookie |
| POST | `/auth/forgot-password` | Public | Request a password-reset email |
| POST | `/auth/reset-password` | Public | Consume a one-time reset token and set a new password |
| GET | `/users/me` | Authenticated | Read the current profile and preferences |
| PATCH | `/users/me` | Authenticated | Update the display name |
| PUT | `/users/me/preferences` | Authenticated | Replace listening preferences |
| PUT | `/users/me/password` | Authenticated | Change password using the current password |
| POST | `/users/me/profile-image` | Authenticated | Upload a JPEG/PNG profile image (when storage is configured) |

### Register

Request:

```json
{
  "username": "listener",
  "email": "listener@example.com",
  "password": "a-long-password-at-least-12-characters",
  "displayName": "Listener",
  "preferredGenres": [],
  "preferredLanguages": []
}
```

Usernames are 3-30 characters and accept letters, digits, dot, underscore, and hyphen. Passwords must be 12-72 characters. Registration always assigns `USER`; clients cannot choose privileged roles.

Login accepts `email` and `password`. Register/login/refresh return `data.accessToken`, `data.tokenType`, `data.expiresInSeconds`, and `data.user`. Refresh credentials are issued as an HttpOnly, SameSite=Strict cookie scoped to `/api/v1/auth`; refresh rotates the opaque token, whose hash is stored server-side. The SPA keeps the access token in memory and sends it as a bearer token. Logout revokes the cookie's current session and expires the cookie.

Password reset accepts `{ "email": "listener@example.com" }` and returns a generic `202 Accepted` response to avoid account enumeration when mail delivery is available. Reset accepts `{ "token": "<email-token>", "newPassword": "a-long-password-at-least-12-characters" }`. Reset requests require `MAIL_ENABLED=true` and valid SMTP settings; with mail disabled, the API reports an explicit service-unavailable error. Reset and refresh tokens are stored only as hashes.

Preferences accept `preferredGenres`, `preferredLanguages`, `dailyListeningLimitSeconds`, and `remindersEnabled`. The lists are limited to 20 entries of at most 80 characters; a non-null listening limit must be 60-86400 seconds.

Profile-image upload uses multipart form field `file`. It requires `S3_ENABLED=true` and the S3-compatible bucket/credentials/public base URL. JPEG and PNG are accepted, with the configured `PROFILE_IMAGE_MAX_BYTES` limit (default 5 MiB).

## 3. Implemented Licensed Catalog, Streaming, and Moderation APIs

The catalog currently contains a small, curated public-domain starter set. Search is limited to song titles and artist names.

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/songs?page=0&size=20&q=` | Public | Paginated approved songs with active streaming permission |
| GET | `/songs/{id}` | Public | Approved song details and license attribution |
| GET | `/stream/{songId}` | Public | Revalidate approval/license; redirect to a curated source or return local MP3 byte ranges |
| POST | `/artist/songs` | ARTIST | Upload MP3 and submit rights/license declaration |
| GET | `/artist/submissions` | ARTIST | List the current artist's submissions and review status |
| GET | `/artist/profile` | ARTIST | Read the artist profile created with the first submission |
| GET | `/admin/submissions` | ADMIN | List pending submissions with rights evidence |
| PATCH | `/admin/submissions/{id}/approve` | ADMIN | Approve a pending, licensed submission for public streaming |
| PATCH | `/admin/submissions/{id}/reject` | ADMIN | Reject a submission; `{ "remarks": "..." }` is required |
| GET | `/admin/songs` | ADMIN | List all catalog songs, including pending, rejected, and removed records |
| DELETE | `/admin/songs/{id}` | ADMIN | Permanently delete a song, its license/submission records, and stored audio |

Song lists return `{ items, page, size, totalElements, totalPages }` inside `ApiResponse`. Each song includes its license type, rights holder, attribution, proof URL, and stream URL.

Artist upload is multipart form data with a JSON `metadata` part and an MP3 `file` part. Metadata includes `title`, `artistName`, `genre`, `language`, `licenseType`, `rightsHolder`, `attributionText`, `licenseProofUrl` (HTTPS), and `rightsConfirmed: true`. MP3 is the only accepted format; the default maximum is 50,000,000 bytes. Rights evidence is mandatory, and artist declarations do not publish automatically. Admin rejection requires a non-blank reason.

Local development uploads are stored under `AUDIO_STORAGE_PATH` (Docker Compose uses a persistent named volume). Production uploads use a private Supabase Storage bucket via its S3-compatible API and are streamed through the backend with byte-range support. Public-domain Commons tracks redirect only after the backend rechecks their approved status and current streaming license; the Commons host handles the byte-range response.

### Remaining planned catalog and streaming APIs

### Planned users

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| DELETE | `/users/me` | Authenticated | Request account deletion |

### Planned catalog extensions

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/songs/trending` | Public | Trending approved songs |
| GET | `/songs/recent` | Public | Recently added |
| GET | `/songs/recommended` | Authenticated/public | Initial recommendation or preference-based fallback |
| GET | `/songs/search?q=&filters` | Public | Search approved songs |
| GET | `/albums/{id}` | Public | Album details |
| GET | `/artists/{id}` | Public | Artist details |
| GET | `/artists/{id}/songs` | Public | Artist-approved songs |

Catalog query parameters:

- `page`, `size`
- `language`, `genre`, `artistId`, `year`, `mood`
- `sort`: `trending`, `recent`, `title`, `playCount`

MVP recommendations may use listening history and preferred genres/languages; they must not imply an advanced AI service.

### Planned listening history

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/history` | Authenticated | Record listening event |
| GET | `/history` | Authenticated | Paginated listening history |
| GET | `/history/daily-summary` | Authenticated | Daily listening duration |

Listening event:

```json
{
  "songId": "uuid",
  "listenedDurationSeconds": 30,
  "completed": false,
  "playedAt": "2026-12-28T13:11:19Z"
}
```

### Planned artist API extensions

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/artist/dashboard` | ARTIST | Submissions and basic statistics |
| POST | `/artist/profile` | USER/ARTIST | Create or update artist profile |
| POST | `/artist/uploads/presign` | ARTIST | Obtain staged upload URL |
| PUT | `/artist/songs/{id}` | ARTIST owner | Update non-published submission |
| DELETE | `/artist/songs/{id}` | ARTIST owner | Withdraw or request removal |
| GET | `/artist/songs` | ARTIST | Artist song list |

An upload is not public until:

1. File validation succeeds.
2. License declaration is complete.
3. Submission is pending or approved per workflow.
4. Admin approval succeeds.

### Planned admin API extensions

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/admin/submissions/{id}` | ADMIN | Submission details |
| PATCH | `/admin/songs/{id}/remove` | ADMIN | Hide a published song without deleting its records |
| PATCH | `/admin/users/{id}/status` | ADMIN | Enable/disable user |
| PATCH | `/admin/artists/{id}/verified` | ADMIN | Update verification |

Approval/rejection requests must include audit remarks when rejection is requested.

### Planned playlists

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/playlists` | Create |
| GET | `/playlists` | Current user's playlists |
| GET | `/playlists/{id}` | Details, public or owner |
| PATCH | `/playlists/{id}` | Rename/update description/privacy |
| DELETE | `/playlists/{id}` | Delete |
| POST | `/playlists/{id}/songs` | Add |
| PATCH | `/playlists/{id}/songs/{songId}/position` | Reorder |
| DELETE | `/playlists/{id}/songs/{songId}` | Remove |

Public playlists are read-only to users who do not own them. Private playlists must be inaccessible to non-owners.

### Planned favorites

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/favorites` | Paginated favorites |
| PUT | `/favorites/{songId}` | Idempotently add |
| DELETE | `/favorites/{songId}` | Idempotently remove |

### Planned wellness and responsible listening

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/wellness/categories` | Public | Wellness category content |
| GET | `/wellness/recommendations` | Authenticated/public | Mood or category suggestions |
| GET | `/preferences/listening` | Authenticated | Read listening preferences |
| PUT | `/preferences/listening` | Authenticated | Update listening preferences |

No response or feature may present wellness content as clinical treatment.

## 4. Planned Downloads

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/songs/{id}/download` | Authenticated | Signed downloadable asset or denied response |
| GET | `/downloads` | Authenticated | Downloadable/saved catalog entries |

Downloads must enforce `downloadAllowed`, active license, approved song status, and optional expiry.

Local device storage is managed by the frontend/PWA. The backend does not store a downloaded device file.

## 5. Planned Common Query Responses

Example:

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

Use stable sort values and return the same page shape for all collections.

## 6. Error Handling

Current error response:

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Request validation failed",
    "details": { "username": "must be between 3 and 30 characters" }
  },
  "timestamp": "2026-12-28T13:11:19Z"
}
```

Current codes:

- `VALIDATION_ERROR`
- `INVALID_REQUEST_BODY`
- `AUTHENTICATION_REQUIRED`
- `ACCESS_DENIED`
- `INVALID_CREDENTIALS`
- `INVALID_REFRESH_TOKEN`
- `ACCOUNT_DISABLED`
- `ACCOUNT_CONFLICT`
- `INVALID_PASSWORD`
- `CURRENT_PASSWORD_INVALID`
- `USER_NOT_FOUND`
- `INVALID_RESET_TOKEN`
- `PASSWORD_RESET_UNAVAILABLE`
- `EMAIL_DELIVERY_FAILED`
- `PROFILE_IMAGE_STORAGE_UNAVAILABLE`
- `INVALID_PROFILE_IMAGE`
- `PROFILE_IMAGE_UPLOAD_FAILED`
- `RESOURCE_CONFLICT`
- `INVALID_REQUEST_PARAMETER`
- `INVALID_PAGINATION`
- `INVALID_SEARCH_QUERY`
- `INVALID_AUDIO_UPLOAD`
- `AUDIO_STORAGE_UNAVAILABLE`
- `AUDIO_NOT_FOUND`
- `AUDIO_SOURCE_UNAVAILABLE`
- `UPLOAD_TOO_LARGE`
- `SONG_NOT_FOUND`
- `SUBMISSION_NOT_FOUND`
- `SUBMISSION_STATE_CONFLICT`
- `ARTIST_NAME_CONFLICT`
- `ARTIST_PROFILE_NOT_FOUND`
- `LICENSE_NOT_STREAMABLE`
- `INTERNAL_ERROR`

Planned codes:

- `RESOURCE_NOT_FOUND`
- `RATE_LIMITED`
- `STREAMING_NOT_PERMITTED`
- `DOWNLOAD_NOT_PERMITTED`
- `STORAGE_UPLOAD_INVALID`

The current API returns `400` for DTO validation failures, `401` for missing/invalid authentication, `403` for insufficient access, `409` for resource conflicts, and `503` when configured email delivery fails. Rate limiting is planned, not implemented.

## 7. Security Requirements

Implemented:

- Spring Security filter chain for JWT.
- Bean Validation on request DTOs.
- Public registration assigns only the `USER` role.
- Refresh/reset tokens are stored as hashes; refresh tokens rotate and use HttpOnly cookies.
- CORS is restricted to configured frontend origins.

Planned hardening and feature requirements:

- Method or service-level role/ownership checks for future artist/admin/user-owned resources.
- Path ID authorization for future user-owned resources.
- Rate limits for login, registration, reset, search, and submissions.
- File magic-byte, extension, size, and duration validation.
- Signed upload/download URL TTL.
- Secrets in environment variables or a secret manager.
- Audit logging for moderation and license changes.

