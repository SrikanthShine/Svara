package com.svara.identity.api;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String username,
        String email,
        String displayName,
        String role,
        String profileImageUrl,
        Instant createdAt,
        ListeningPreferencesResponse preferences
) {
}
