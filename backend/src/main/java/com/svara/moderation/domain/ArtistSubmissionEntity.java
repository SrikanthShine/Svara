package com.svara.moderation.domain;

import com.svara.catalog.domain.ArtistEntity;
import com.svara.catalog.domain.SongEntity;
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
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "artist_submissions")
public class ArtistSubmissionEntity {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "artist_id", nullable = false)
    private ArtistEntity artist;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "song_id", nullable = false, unique = true)
    private SongEntity song;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SubmissionStatus status;

    @Column(name = "admin_remarks", columnDefinition = "text")
    private String adminRemarks;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Version
    @Column(nullable = false)
    private long version;

    protected ArtistSubmissionEntity() {
    }

    public ArtistSubmissionEntity(UUID id, ArtistEntity artist, SongEntity song) {
        this.id = id;
        this.artist = artist;
        this.song = song;
        this.status = SubmissionStatus.PENDING;
    }

    @PrePersist
    void onCreate() {
        submittedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public ArtistEntity getArtist() {
        return artist;
    }

    public SongEntity getSong() {
        return song;
    }

    public SubmissionStatus getStatus() {
        return status;
    }

    public String getAdminRemarks() {
        return adminRemarks;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void review(SubmissionStatus status, String remarks, UUID reviewerId, Instant reviewedAt) {
        this.status = status;
        this.adminRemarks = remarks;
        this.reviewedBy = reviewerId;
        this.reviewedAt = reviewedAt;
    }
}
