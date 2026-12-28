# Svara

Svara is a free music platform designed around legally distributed music, independent artists, traditional music discovery, and responsible listening.

The current implementation includes email/password authentication, profiles and listening preferences, a small rights-checked public-domain catalog, a persistent HTML5 player, and an ARTIST upload workflow that keeps submissions private until ADMIN approval. Artist audio can use local storage for development or a private Supabase Storage bucket in production.

## Requirements

- Node.js 20+
- Java 21+
- Maven 3.9+ (or run the backend with Docker)
- Docker Desktop / Docker Engine for the complete Compose setup

## Quick start with Docker Compose

1. Copy `.env.example` to `.env`.
2. Generate a 32-byte random JWT key and place its Base64 output in `JWT_SECRET`:

   ```powershell
   node -e "console.log(require('crypto').randomBytes(32).toString('base64'))"
   ```

3. Set a local-only PostgreSQL password in `.env`.
4. Start the stack:

   ```powershell
   docker compose up --build
   ```

5. Open the frontend at <http://localhost:5173>.
6. Verify the backend at <http://localhost:8080/api/v1/health>.
7. Confirm database readiness at <http://localhost:8080/actuator/health/readiness>.
8. View API documentation at <http://localhost:8080/swagger-ui.html>.

Compose starts PostgreSQL, the Spring Boot backend, and the Vite development server. The frontend calls the backend directly at `VITE_API_BASE_URL`; CORS is restricted to the configured frontend origin. New accounts receive the `USER` role only.

Stop the stack with `Ctrl+C`, or run `docker compose down`. To preserve local database data, the named `postgres-data` volume is retained by `down`; remove it explicitly with `docker compose down -v` only when you intend to delete that data.

## Run frontend independently

```powershell
Set-Location frontend
npm install
npm run dev
```

By default, Vite proxies `/api` requests to `http://localhost:8080`. To use another backend, set `VITE_API_BASE_URL` in `frontend/.env.local`, for example `http://localhost:8080/api/v1`.

Useful frontend commands:

```powershell
npm test
npm run lint
npm run build
```

## Run backend independently

Start PostgreSQL first. You can start just the database using `docker compose up -d postgres`, or use a local PostgreSQL instance. Copy `.env.example` to `.env` and configure the database variables in the shell or your IDE run configuration.

```powershell
Set-Location backend
mvn spring-boot:run
```

The backend listens on port `8080` by default. Configure database access with `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD`; set `JWT_SECRET` to Base64-encoded random key material as above. Swagger UI is at `/swagger-ui.html`; OpenAPI JSON is at `/v3/api-docs`.

Password reset is disabled unless `MAIL_ENABLED=true`, `MAIL_FROM`, and SMTP settings are configured. Profile image upload is disabled unless S3-compatible storage is configured with `S3_ENABLED=true`, `S3_BUCKET`, `S3_REGION`, access/secret keys, and `S3_PUBLIC_BASE_URL`. Images are validated as JPEG/PNG and limited by `PROFILE_IMAGE_MAX_BYTES`.

## Configuration

`.env.example` documents local configuration names and contains no production credentials. Spring Boot reads database, JWT, SMTP, S3, server, and CORS values from environment variables. Vite exposes only `VITE_`-prefixed values to browser code; never place secrets in frontend environment variables.

For durable artist audio on Render's free plan, set `AUDIO_STORAGE_PROVIDER=supabase` and configure `SUPABASE_STORAGE_ENDPOINT`, `SUPABASE_STORAGE_REGION`, `SUPABASE_STORAGE_BUCKET`, `SUPABASE_STORAGE_ACCESS_KEY_ID`, and `SUPABASE_STORAGE_SECRET_ACCESS_KEY` on the backend service. Create a private Supabase Storage bucket and use the endpoint, region, and generated S3 credentials from the Supabase Storage S3 settings. Keep the S3 secret key only in Render's backend environment; do not add it to Vercel or frontend variables. The backend enforces a 50,000,000-byte upload limit to fit Supabase Free's 50 MB maximum.

Access tokens remain in frontend memory. Refresh tokens are opaque, stored hashed in PostgreSQL, rotated on refresh, and delivered only through an HttpOnly, SameSite cookie. Enable `AUTH_COOKIE_SECURE=true` behind HTTPS in production. Password reset and profile image upload need external SMTP and S3-compatible credentials, respectively.

Administrators must be provisioned out-of-band; public registration cannot create `ARTIST` or `ADMIN` accounts. Rate limiting, email verification, and account deletion are not part of this milestone.

## Music catalog and uploads

The Flyway V2 migration seeds three public-domain recordings with Wikimedia Commons source and license metadata:

- [Anchors Aweigh](https://commons.wikimedia.org/wiki/File:%22Anchors_Aweigh%22,_sung_by_the_U.S._Naval_Academy%27s_Midshipmen_Glee_Club.mp3) — U.S. Naval Academy Midshipmen Glee Club.
- [Columbia's Pride](https://commons.wikimedia.org/wiki/File:%22Columbia%27s_Pride%22_(1914)_by_John_Philip_Sousa,_performed_by_the_U.S._Marine_Band_directed_by_Col._Jason_K._Fettig.ogg) — John Philip Sousa, performed by the U.S. Marine Band.
- [Drunken Sailor](https://commons.wikimedia.org/wiki/File:%22Dunken_Sailor%22_sung_by_the_USNA%27s_Midshipmen_Glee_Club.mp3) — traditional shanty performed by the U.S. Naval Academy Midshipmen Glee Club.

The player links each track's rights/source record. Playback is streamed from Wikimedia Commons, so availability depends on that host. Svara does not scrape or proxy audio from YouTube, Spotify, or other music services.

Artist uploads accept MP3 only, up to 50,000,000 bytes by default. Required fields include the rights holder, license basis, attribution, an HTTPS evidence URL, and an explicit rights confirmation. New submissions are private until an ADMIN reviews and approves them. Local development uploads are stored under `AUDIO_STORAGE_PATH`; Docker Compose persists them in the `audio-data` volume. Production Supabase audio remains in a private bucket and is streamed through the backend after catalog and license checks.

Administrators can review submissions and manage the full catalog from the admin navigation. Permanent song deletion removes its catalog, license, and submission records along with its stored audio; the admin UI asks for confirmation before deleting.

Public registration creates only `USER` accounts. To provision a test artist, register normally, then promote that account out-of-band:

```powershell
docker compose exec postgres psql -U svara -d svara
```

In the `psql` prompt, set the exact registered email:

```sql
UPDATE users SET role = 'ARTIST' WHERE email = 'artist@example.com';
```

To grant moderation access, an administrator must be provisioned out-of-band by setting `role = 'ADMIN'` for a trusted account. Never expose database administration credentials or an account-promotion endpoint to the public frontend.

Music APIs include `GET /api/v1/songs`, `GET /api/v1/songs/{id}`, `GET /api/v1/stream/{songId}`, `POST /api/v1/artist/songs`, `GET /api/v1/artist/profile`, `GET /api/v1/artist/submissions`, and the ADMIN `/api/v1/admin/submissions` review endpoints. See [docs/api-design.md](docs/api-design.md) for request shapes and access rules.

## Project layout

```text
.
├── backend/       Spring Boot modular monolith
├── frontend/      React + Vite application
├── docs/          Product and architecture documentation
├── docker-compose.yml
├── .env.example
└── README.md
```

Architecture and implementation plans are in [docs/architecture.md](docs/architecture.md), [docs/database-design.md](docs/database-design.md), [docs/api-design.md](docs/api-design.md), [docs/development-roadmap.md](docs/development-roadmap.md), and [docs/project-structure.md](docs/project-structure.md).

