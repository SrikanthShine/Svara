# 1. Product Overview

## 1.1 Product Name
**Svara – Free Music for Everyone**

## 1.2 Product Vision

To create an accessible, free and community-driven music streaming platform that makes music available to everyone while preserving cultural heritage, supporting independent artists and promoting healthy listening habits.

## 1.3 Problem Statement

Existing music platforms often depend on paid subscriptions, advertisements and internet connectivity. Traditional folk and classical music receive comparatively less attention, while independent artists struggle to reach audiences.

Svara addresses these problems by providing:

- Free music streaming without mandatory subscriptions.
- Legally accessible music without intrusive advertisements.
- Offline listening for supported tracks.
- A dedicated space for folk, classical and regional music.
- Music discovery based on mood, language and cultural preferences.
- A platform for independent artists.
- Music therapy and wellness-oriented listening experiences.
- Responsible listening features to prevent excessive usage.

## 1.4 Target Audience

1. Students looking for free music.
2. People who enjoy old and traditional songs.
3. Listeners interested in Indian folk and classical music.
4. Independent musicians and emerging artists.
5. People looking for relaxation and meditation music.
6. Users with limited or inconsistent internet connectivity.
7. People interested in discovering music across different languages and cultures.

# 2. Product Goals

### Primary Goals

- Make legally available music accessible for free.
- Provide a smooth and responsive music streaming experience.
- Encourage discovery of traditional and regional music.
- Support independent musicians.
- Allow users to organize and save their favorite music.
- Provide an offline listening experience where licensing permits.
- Promote healthy listening habits.

### Success Metrics

| Metric | Target |
|---|---|
| User registration | 1,000 users in initial launch |
| Streaming success rate | Above 99% |
| Player startup time | Under 3 seconds under normal conditions |
| User retention | 30% monthly retention |
| Playlist creation | 30% of active users |
| Artist uploads | 50 initial artists |
| Mobile responsiveness | All major screen sizes |

# 3. Important Product and Copyright Policy

The platform will not require users to pay for music.

However, free access does not mean unrestricted access to copyrighted songs.

The platform must obtain appropriate permissions or use music that is legally available for distribution.

Supported music sources:

1. Public-domain recordings.
2. Creative Commons music, respecting each license.
3. Independent artists who explicitly grant streaming rights.
4. Artist-uploaded original music.
5. Properly licensed music from distribution partners.

Every track should store its license information, attribution requirements and permitted usage.

Offline downloads must only be enabled when the applicable license allows them.

The platform must not scrape copyrighted music from YouTube, Spotify or other services.

# 4. Core Features

## 4.1 User Authentication

Users should be able to:

- Register using email and password.
- Log in and log out.
- Reset forgotten passwords.
- Update their profile.
- Upload a profile picture.
- Choose preferred languages and music genres.
- Manage their account.

Authentication requirements:
- Spring Security.
- JWT-based authentication.
- BCrypt password hashing.
- Role-based authorization.

Roles:
- USER
- ARTIST
- ADMIN

## 4.2 Music Streaming

The primary feature of the platform.

Users can:

- Play and pause songs.
- Skip to the next or previous song.
- Seek through a track.
- Adjust volume.
- Enable repeat and shuffle.
- View currently playing song information.
- Continue playback while navigating between pages.
- View album artwork and song details.

Player should support:
- MP3 and other approved audio formats.
- Audio streaming using HTTP range requests.
- Playback progress tracking.
- Recently played songs.
- Queue management.

## 4.3 Music Discovery

Provide a discovery page where users can explore music.

Categories:

- Trending music.
- Recently added.
- Popular songs.
- Recommended songs.
- Old classics.
- Folk music.
- Classical music.
- Regional music.
- Independent artists.
- Instrumental music.

Users should be able to filter music by:

- Language.
- Genre.
- Artist.
- Release year.
- Mood.
- Duration.

## 4.4 Traditional Music Preservation

A dedicated section for preserving traditional music.

Categories:

- Indian classical music.
- Carnatic music.
- Hindustani music.
- Folk music.
- Regional songs.
- Traditional instruments.
- Devotional and spiritual music.
- Historical recordings.

Each track can contain additional information:

- Origin and region.
- Language.
- Artist and performer.
- Historical background.
- Musical instruments.
- Cultural significance.

This feature differentiates Svara from conventional music streaming platforms.

## 4.5 Search Functionality

Users can search for:

- Songs.
- Artists.
- Albums.
- Playlists.
- Genres.
- Languages.

Search should support:
- Partial matching.
- Case-insensitive matching.
- Search suggestions.
- Search history.
- Filters.

## 4.6 Playlists and Favorites

Users should be able to:

- Create custom playlists.
- Rename playlists.
- Delete playlists.
- Add and remove songs.
- Reorder songs.
- Make playlists public or private.
- Like songs.
- View favorite songs.

Predefined playlists:

- Morning Motivation.
- Relaxing Music.
- Study Focus.
- Classical Collection.
- Nostalgic Hits.
- Travel Playlist.
- Meditation.

## 4.7 Offline Music

Users can save supported tracks for offline listening.

Requirements:

- Download eligible tracks.
- View downloaded songs.
- Remove downloaded songs.
- Play downloaded music without internet.
- Display available storage information.

Implementation should respect music licensing restrictions.

For the first release, offline downloads can be limited to explicitly downloadable tracks.

## 4.8 Independent Artist Platform

Artists should have their own dashboard.

Artist functionality:

- Register as an artist.
- Create an artist profile.
- Upload original music.
- Upload album artwork.
- Add song title, genre and language.
- Add lyrics and song descriptions.
- Specify copyright ownership.
- Provide license and distribution permissions.
- Submit tracks for admin approval.
- Edit or remove their tracks.
- View streaming statistics.

Admin approval is mandatory before a new track becomes publicly available.

## 4.9 Music Therapy and Wellness

Create a dedicated wellness section.

Categories:

- Relaxation.
- Meditation.
- Sleep.
- Focus.
- Stress relief.
- Nature sounds.
- Breathing exercises.

Features:

- Mood-based music suggestions.
- Relaxation playlists.
- Guided breathing sessions.
- Sleep timer.
- Daily listening suggestions.

Important: This feature is for general wellness and relaxation, not a replacement for professional medical treatment or clinically validated music therapy.

## 4.10 Responsible Listening

To address excessive listening and noise pollution:

- Display daily listening duration.
- Allow users to configure listening reminders.
- Provide optional listening limits.
- Include a sleep timer.
- Display headphone safety reminders.
- Offer an optional break notification.
- Provide a responsible listening information page.

These features should be optional and non-intrusive.

# 5. User Interface Requirements

## 5.1 Home Page

The home page should contain:

- Navigation sidebar.
- Search bar.
- User profile.
- Recently played music.
- Recommended playlists.
- Trending songs.
- Traditional music section.
- Independent artist recommendations.
- Persistent bottom music player.

## 5.2 Music Player

The player should contain:

- Album artwork.
- Song title.
- Artist name.
- Play/pause button.
- Previous/next buttons.
- Progress bar.
- Current playback duration.
- Total duration.
- Volume control.
- Shuffle.
- Repeat.
- Queue.

## 5.3 Main Pages

1. Landing page.
2. Login page.
3. Registration page.
4. Home page.
5. Explore page.
6. Search results page.
7. Song details page.
8. Artist details page.
9. Album details page.
10. Playlist details page.
11. User library.
12. Favorites.
13. Downloads.
14. Wellness section.
15. User profile.
16. Artist dashboard.
17. Admin dashboard.

# 6. Technology Stack

## Frontend

- React.js
- Vite
- JavaScript or TypeScript
- Tailwind CSS
- React Router
- Axios
- Zustand or Context API
- HTML5 Audio API

## Backend

- Java 21+
- Spring Boot
- Spring Web
- Spring Security
- Spring Data JPA
- Hibernate
- JWT Authentication
- Bean Validation
- Maven

## Database

- PostgreSQL

## Storage

- Cloudflare R2 or another S3-compatible object storage.
- Store audio files and album artwork separately from the relational database.

## Additional Technologies

- Redis (optional caching).
- Docker.
- Git and GitHub.
- Postman.
- Swagger / OpenAPI.
- GitHub Actions for CI/CD.

# 7. System Architecture

The application follows a three-tier architecture.

### Frontend Layer
React handles:
- User interface.
- Authentication state.
- Music player.
- API integration.
- Playlist management.
- Search and discovery.

### Backend Layer
Spring Boot handles:
- Authentication and authorization.
- User management.
- Song management.
- Playlist management.
- Streaming authorization.
- Artist management.
- Admin operations.
- Listening history.

### Data Layer
PostgreSQL stores:
- Users.
- Songs metadata.
- Artists.
- Albums.
- Playlists.
- Favorites.
- Listening history.
- Licensing information.

Object storage contains:
- Audio files.
- Album artwork.
- Artist profile images.

# 8. Database Design

Proposed entities:

### User
- id
- username
- email
- password
- role
- profileImage
- createdAt

### Artist
- id
- userId
- artistName
- biography
- profileImage
- verified

### Song
- id
- title
- artistId
- albumId
- genre
- language
- duration
- audioStorageKey
- coverImage
- releaseDate
- status
- playCount
- createdAt

### Album
- id
- title
- artistId
- coverImage
- releaseDate

### Playlist
- id
- userId
- name
- description
- isPublic
- createdAt

### PlaylistSong
- id
- playlistId
- songId
- position

### Favorite
- id
- userId
- songId
- createdAt

### ListeningHistory
- id
- userId
- songId
- playedAt
- listenedDuration

### MusicLicense
- id
- songId
- licenseType
- rightsHolder
- attributionText
- streamingAllowed
- downloadAllowed
- licenseProofUrl
- expiryDate

### ArtistSubmission
- id
- artistId
- songId
- submissionStatus
- adminRemarks
- submittedAt

### ListeningPreference
- id
- userId
- preferredGenres
- preferredLanguages
- dailyListeningLimit
- remindersEnabled

# 9. REST API Design

Base URL: `/api/v1`

### Authentication

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /auth/register | Register |
| POST | /auth/login | Login |
| POST | /auth/refresh | Refresh token |
| POST | /auth/forgot-password | Reset request |
| GET | /users/me | Current user |

### Songs

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /songs | Get all songs |
| GET | /songs/{id} | Song details |
| GET | /songs/trending | Trending songs |
| GET | /songs/recent | Recently added |
| GET | /songs/recommended | Recommendations |
| GET | /songs/search?q= | Search songs |
| POST | /artist/songs | Upload song |
| PUT | /artist/songs/{id} | Update song |
| DELETE | /artist/songs/{id} | Delete song |

### Streaming

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /stream/{songId} | Stream audio |
| POST | /history | Save listening history |
| GET | /history | User listening history |

The streaming endpoint should support HTTP Range requests and return appropriate partial-content responses.

### Playlists

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /playlists | Create playlist |
| GET | /playlists | User playlists |
| GET | /playlists/{id} | Playlist details |
| POST | /playlists/{id}/songs | Add song |
| DELETE | /playlists/{id}/songs/{songId} | Remove song |
| DELETE | /playlists/{id} | Delete playlist |

### Favorites

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /favorites/{songId} | Add favorite |
| DELETE | /favorites/{songId} | Remove favorite |
| GET | /favorites | Get favorites |

### Artist

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /artists/{id} | Artist details |
| GET | /artists/{id}/songs | Artist songs |
| GET | /artist/dashboard | Artist dashboard |
| POST | /artist/songs | Submit music |

### Admin

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /admin/submissions | Pending submissions |
| PATCH | /admin/songs/{id}/approve | Approve song |
| PATCH | /admin/songs/{id}/reject | Reject song |
| DELETE | /admin/songs/{id} | Remove song |

# 10. Security Requirements

- Use Spring Security.
- Use BCrypt password hashing.
- Implement JWT-based authentication.
- Apply role-based authorization.
- Validate all incoming requests.
- Restrict file upload types and file sizes.
- Verify artist ownership of uploaded tracks.
- Protect admin APIs.
- Apply API rate limiting.
- Use HTTPS.
- Store secrets in environment variables.
- Use signed or time-limited audio URLs where appropriate.
- Never expose private storage credentials to the frontend.
- Verify music distribution rights before publishing.

# 11. Non-Functional Requirements

### Performance
- Fast page loading.
- Efficient database queries.
- Audio streaming without loading the entire file into memory.
- Pagination for song listings.
- Caching for frequently accessed metadata.

### Scalability
- Separate audio storage from application servers.
- Use CDN delivery for audio files.
- Keep backend services stateless where possible.
- Support future horizontal scaling.

### Reliability
- Proper exception handling.
- Logging and monitoring.
- Database backups.
- Graceful handling of failed streams.
- Retry mechanisms for transient failures.

### Accessibility
- Keyboard-accessible player.
- Screen-reader-friendly controls.
- Responsive design.
- Adjustable font sizes.
- Clear visual feedback.

# 12. Deployment Architecture

### Frontend
Deploy React application using:
- Vercel or Cloudflare Pages.

### Backend
Deploy Spring Boot application using:
- Render, Railway or a VPS.

### Database
Use:
- Neon PostgreSQL or another managed PostgreSQL provider.

### Audio Storage
Use:
- Cloudflare R2 or S3-compatible object storage.

### Deployment Flow

1. Push source code to GitHub.
2. GitHub Actions runs automated tests.
3. Build the React frontend.
4. Build the Spring Boot JAR.
5. Deploy the backend.
6. Deploy the frontend.
7. Configure database connection.
8. Configure storage credentials.
9. Configure production environment variables.
10. Connect frontend and backend through HTTPS.

The free deployment options have usage limits and may not support unlimited audio streaming. Actual production operating costs must be evaluated separately.

# 13. MVP Scope

The first version should focus on the essential features rather than trying to implement everything immediately.

### Phase 1 – Core Platform

- User registration and login.
- Home page.
- Music catalog.
- Search.
- Music player.
- Play/pause/seek.
- Favorites.
- Playlists.
- Basic listening history.

### Phase 2 – Artist Platform

- Artist registration.
- Artist dashboard.
- Music uploads.
- Metadata management.
- License declaration.
- Admin approval.

### Phase 3 – Advanced Features

- Offline downloads.
- Music recommendations.
- Mood-based discovery.
- Traditional music library.
- Listening analytics.
- Wellness section.
- Listening reminders.

### Phase 4 – Production Improvements

- CDN integration.
- Caching.
- Performance optimization.
- Automated testing.
- Monitoring.
- Security audits.
- Scalable deployment.

# 14. Out of Scope for Initial MVP

- AI-generated music.
- Live radio broadcasting.
- Social networking and direct messaging.
- Paid subscription plans.
- Complex recommendation algorithms.
- Advanced music editing.
- Live concert streaming.

# 15. Acceptance Criteria

The MVP is considered complete when:

1. A new user can register and log in.
2. A user can browse available songs.
3. A user can search for a song or artist.
4. A user can play, pause, seek and skip songs.
5. Audio streaming works correctly.
6. A user can create and manage playlists.
7. A user can add songs to favorites.
8. A user's listening history is saved.
9. An artist can submit original music.
10. An admin can approve or reject submissions.
11. Unauthorized users cannot access protected APIs.
12. The application works on desktop and mobile.
13. The application is deployed and accessible through a public URL.
14. Only appropriately licensed music is available for playback and download.

# 16. Future Enhancements

- AI-powered music recommendations.
- Natural-language music search.
- Community-curated playlists.
- Regional music discovery.
- Lyrics synchronization.
- Artist analytics.
- Collaborative playlists.
- Music similarity search.
- Podcast support.
- Progressive Web App (PWA).
- Multi-device listening synchronization.

# 17. Final Product Objective

Svara is intended to be more than another music player.

It should become a free and accessible music ecosystem where users discover music, independent artists grow their audiences, traditional music is preserved, and people develop healthier relationships with music.

The primary principle is simple:

**Music should be accessible to everyone, while the rights of the people who create it are respected.**