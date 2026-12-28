CREATE TABLE artists (
    id UUID PRIMARY KEY,
    user_id UUID UNIQUE REFERENCES users(id) ON DELETE RESTRICT,
    artist_name VARCHAR(150) NOT NULL,
    biography TEXT,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE songs (
    id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    artist_id UUID NOT NULL REFERENCES artists(id) ON DELETE RESTRICT,
    genre VARCHAR(100) NOT NULL,
    language VARCHAR(100) NOT NULL,
    duration_seconds INTEGER,
    audio_storage_key VARCHAR(512) UNIQUE,
    external_audio_url VARCHAR(2048),
    status VARCHAR(16) NOT NULL,
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_songs_status CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED', 'REMOVED')),
    CONSTRAINT ck_songs_duration_positive CHECK (duration_seconds IS NULL OR duration_seconds > 0),
    CONSTRAINT ck_songs_single_audio_source CHECK (
        (audio_storage_key IS NOT NULL AND external_audio_url IS NULL)
        OR (audio_storage_key IS NULL AND external_audio_url IS NOT NULL)
    )
);

CREATE INDEX ix_songs_status_created_at ON songs(status, created_at DESC);
CREATE INDEX ix_songs_artist_status ON songs(artist_id, status);

CREATE TABLE music_licenses (
    id UUID PRIMARY KEY,
    song_id UUID NOT NULL UNIQUE REFERENCES songs(id) ON DELETE RESTRICT,
    license_type VARCHAR(32) NOT NULL,
    rights_holder VARCHAR(255) NOT NULL,
    attribution_text TEXT NOT NULL,
    proof_url VARCHAR(1024) NOT NULL,
    streaming_allowed BOOLEAN NOT NULL,
    download_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    effective_at TIMESTAMPTZ NOT NULL,
    expiry_at TIMESTAMPTZ,
    reviewed_by UUID REFERENCES users(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMPTZ,
    CONSTRAINT ck_music_licenses_type CHECK (
        license_type IN ('PUBLIC_DOMAIN', 'CC_BY', 'CC_BY_SA', 'ARTIST_OWNED')
    )
);

CREATE TABLE artist_submissions (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL REFERENCES artists(id) ON DELETE RESTRICT,
    song_id UUID NOT NULL UNIQUE REFERENCES songs(id) ON DELETE RESTRICT,
    status VARCHAR(16) NOT NULL,
    admin_remarks TEXT,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMPTZ,
    reviewed_by UUID REFERENCES users(id) ON DELETE SET NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_artist_submissions_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX ix_artist_submissions_status_submitted_at
    ON artist_submissions(status, submitted_at);
CREATE INDEX ix_artist_submissions_artist_submitted_at
    ON artist_submissions(artist_id, submitted_at DESC);

INSERT INTO artists (id, artist_name, verified) VALUES
    ('00000000-0000-0000-0000-000000000101', 'U.S. Naval Academy Midshipmen Glee Club', TRUE),
    ('00000000-0000-0000-0000-000000000102', 'U.S. Marine Band', TRUE);

INSERT INTO songs (
    id, title, artist_id, genre, language, audio_storage_key, external_audio_url, status
) VALUES
    (
        '00000000-0000-0000-0000-000000000201',
        'Anchors Aweigh',
        '00000000-0000-0000-0000-000000000101',
        'March',
        'English',
        NULL,
        'https://upload.wikimedia.org/wikipedia/commons/b/b3/%22Anchors_Aweigh%22%2C_sung_by_the_U.S._Naval_Academy%27s_Midshipmen_Glee_Club.mp3',
        'APPROVED'
    ),
    (
        '00000000-0000-0000-0000-000000000202',
        'Columbia''s Pride',
        '00000000-0000-0000-0000-000000000102',
        'March',
        'Instrumental',
        NULL,
        'https://upload.wikimedia.org/wikipedia/commons/7/73/%22Columbia%27s_Pride%22_%281914%29_by_John_Philip_Sousa%2C_performed_by_the_U.S._Marine_Band_directed_by_Col._Jason_K._Fettig.ogg',
        'APPROVED'
    ),
    (
        '00000000-0000-0000-0000-000000000203',
        'Drunken Sailor',
        '00000000-0000-0000-0000-000000000101',
        'Sea shanty',
        'English',
        NULL,
        'https://upload.wikimedia.org/wikipedia/commons/0/08/%22Dunken_Sailor%22_sung_by_the_USNA%27s_Midshipmen_Glee_Club.mp3',
        'APPROVED'
    );

INSERT INTO music_licenses (
    id, song_id, license_type, rights_holder, attribution_text, proof_url,
    streaming_allowed, download_allowed, effective_at, reviewed_at
) VALUES
    (
        '00000000-0000-0000-0000-000000000301',
        '00000000-0000-0000-0000-000000000201',
        'PUBLIC_DOMAIN',
        'United States Navy',
        'Performed by the U.S. Naval Academy Midshipmen Glee Club, circa 1977. Public-domain recording. Source: https://www.usna.edu/USNABand/about/anchors.php. License record: Wikimedia Commons.',
        'https://commons.wikimedia.org/wiki/File:%22Anchors_Aweigh%22,_sung_by_the_U.S._Naval_Academy%27s_Midshipmen_Glee_Club.mp3',
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        '00000000-0000-0000-0000-000000000302',
        '00000000-0000-0000-0000-000000000202',
        'PUBLIC_DOMAIN',
        'United States Marine Band',
        'John Philip Sousa, performed by the U.S. Marine Band. Public-domain recording. Source: https://www.marineband.marines.mil/Audio-Resources/The-Complete-Marches-of-John-Philip-Sousa/Columbias-Pride-March/. License record: Wikimedia Commons.',
        'https://commons.wikimedia.org/wiki/File:%22Columbia%27s_Pride%22_(1914)_by_John_Philip_Sousa,_performed_by_the_U.S._Marine_Band_directed_by_Col._Jason_K._Fettig.ogg',
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        '00000000-0000-0000-0000-000000000303',
        '00000000-0000-0000-0000-000000000203',
        'PUBLIC_DOMAIN',
        'United States Navy',
        'Traditional sea shanty performed by the U.S. Naval Academy Midshipmen Glee Club, circa 1977. Public-domain recording. Source: https://www.usna.edu/USNABand/about/anchors.php. License record: Wikimedia Commons.',
        'https://commons.wikimedia.org/wiki/File:%22Dunken_Sailor%22_sung_by_the_USNA%27s_Midshipmen_Glee_Club.mp3',
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    );
