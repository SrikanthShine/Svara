package com.svara.catalog.domain;

import com.svara.license.domain.MusicLicenseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "songs")
public class SongEntity {
    @Id
    private UUID id;

    @Column(nullable = false, length = 200)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "artist_id", nullable = false)
    private ArtistEntity artist;

    @Column(nullable = false, length = 100)
    private String genre;

    @Column(nullable = false, length = 100)
    private String language;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "audio_storage_key", unique = true, length = 512)
    private String audioStorageKey;

    @Column(name = "external_audio_url", length = 2048)
    private String externalAudioUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SongStatus status;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToOne(mappedBy = "song", fetch = FetchType.LAZY)
    private MusicLicenseEntity license;

    protected SongEntity() {
    }

    public SongEntity(
            UUID id,
            String title,
            ArtistEntity artist,
            String genre,
            String language,
            String audioStorageKey,
            SongStatus status
    ) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.genre = genre;
        this.language = language;
        this.audioStorageKey = audioStorageKey;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public ArtistEntity getArtist() {
        return artist;
    }

    public String getGenre() {
        return genre;
    }

    public String getLanguage() {
        return language;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public String getAudioStorageKey() {
        return audioStorageKey;
    }

    public String getExternalAudioUrl() {
        return externalAudioUrl;
    }

    public SongStatus getStatus() {
        return status;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public MusicLicenseEntity getLicense() {
        return license;
    }

    public void setStatus(SongStatus status) {
        this.status = status;
    }

    public void setLicense(MusicLicenseEntity license) {
        this.license = license;
    }
}
