package com.svara.license.domain;

import com.svara.catalog.domain.SongEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "music_licenses")
public class MusicLicenseEntity {
    @Id
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "song_id", nullable = false, unique = true)
    private SongEntity song;

    @Enumerated(EnumType.STRING)
    @Column(name = "license_type", nullable = false, length = 32)
    private LicenseType licenseType;

    @Column(name = "rights_holder", nullable = false, length = 255)
    private String rightsHolder;

    @Column(name = "attribution_text", nullable = false, columnDefinition = "text")
    private String attributionText;

    @Column(name = "proof_url", nullable = false, length = 1024)
    private String proofUrl;

    @Column(name = "streaming_allowed", nullable = false)
    private boolean streamingAllowed;

    @Column(name = "download_allowed", nullable = false)
    private boolean downloadAllowed;

    @Column(name = "effective_at", nullable = false)
    private Instant effectiveAt;

    @Column(name = "expiry_at")
    private Instant expiryAt;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected MusicLicenseEntity() {
    }

    public MusicLicenseEntity(
            UUID id,
            SongEntity song,
            LicenseType licenseType,
            String rightsHolder,
            String attributionText,
            String proofUrl,
            boolean streamingAllowed,
            boolean downloadAllowed,
            Instant effectiveAt
    ) {
        this.id = id;
        this.song = song;
        this.licenseType = licenseType;
        this.rightsHolder = rightsHolder;
        this.attributionText = attributionText;
        this.proofUrl = proofUrl;
        this.streamingAllowed = streamingAllowed;
        this.downloadAllowed = downloadAllowed;
        this.effectiveAt = effectiveAt;
        song.setLicense(this);
    }

    public UUID getId() {
        return id;
    }

    public LicenseType getLicenseType() {
        return licenseType;
    }

    public String getRightsHolder() {
        return rightsHolder;
    }

    public String getAttributionText() {
        return attributionText;
    }

    public String getProofUrl() {
        return proofUrl;
    }

    public boolean isStreamingAllowed() {
        return streamingAllowed;
    }

    public boolean isDownloadAllowed() {
        return downloadAllowed;
    }

    public Instant getEffectiveAt() {
        return effectiveAt;
    }

    public Instant getExpiryAt() {
        return expiryAt;
    }

    public void markReviewed(UUID reviewerId, Instant reviewedAt) {
        this.reviewedBy = reviewerId;
        this.reviewedAt = reviewedAt;
    }
}
