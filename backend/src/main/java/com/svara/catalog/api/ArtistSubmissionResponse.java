package com.svara.catalog.api;

import java.time.Instant;
import java.util.UUID;

public record ArtistSubmissionResponse(
        UUID id,
        UUID songId,
        String songTitle,
        String artistName,
        String status,
        String licenseType,
        String rightsHolder,
        String attributionText,
        String licenseProofUrl,
        String adminRemarks,
        Instant submittedAt,
        Instant reviewedAt
) {
}
