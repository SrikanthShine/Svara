package com.svara.moderation.api;

import com.svara.catalog.domain.SongStatus;
import java.time.Instant;
import java.util.UUID;

public record AdminSongResponse(
        UUID id,
        String title,
        String artistName,
        SongStatus status,
        Instant createdAt
) {
}
