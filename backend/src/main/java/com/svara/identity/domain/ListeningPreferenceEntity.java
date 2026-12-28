package com.svara.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "listening_preferences")
public class ListeningPreferenceEntity {
    @Id
    private UUID id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserEntity user;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "preferred_genres", nullable = false, columnDefinition = "jsonb")
    private List<String> preferredGenres = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "preferred_languages", nullable = false, columnDefinition = "jsonb")
    private List<String> preferredLanguages = new ArrayList<>();

    @Column(name = "daily_listening_limit_seconds")
    private Integer dailyListeningLimitSeconds;

    @Column(name = "reminders_enabled", nullable = false)
    private boolean remindersEnabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ListeningPreferenceEntity() {
    }

    public ListeningPreferenceEntity(UUID id, UserEntity user) {
        this.id = id;
        this.user = user;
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

    public List<String> getPreferredGenres() {
        return preferredGenres;
    }

    public List<String> getPreferredLanguages() {
        return preferredLanguages;
    }

    public Integer getDailyListeningLimitSeconds() {
        return dailyListeningLimitSeconds;
    }

    public boolean isRemindersEnabled() {
        return remindersEnabled;
    }

    public void update(
            List<String> preferredGenres,
            List<String> preferredLanguages,
            Integer dailyListeningLimitSeconds,
            boolean remindersEnabled
    ) {
        this.preferredGenres = new ArrayList<>(preferredGenres);
        this.preferredLanguages = new ArrayList<>(preferredLanguages);
        this.dailyListeningLimitSeconds = dailyListeningLimitSeconds;
        this.remindersEnabled = remindersEnabled;
    }
}
