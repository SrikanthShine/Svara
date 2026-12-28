package com.svara.catalog.api;

import java.time.Instant;
import java.util.UUID;

public record SongResponse(
        UUID id,
        String title,
        String artistName,
        String genre,
        String language,
        Integer durationSeconds,
        String licenseType,
        String rightsHolder,
        String attributionText,
        String licenseProofUrl,
        String streamUrl,
        Instant createdAt
) {
}
