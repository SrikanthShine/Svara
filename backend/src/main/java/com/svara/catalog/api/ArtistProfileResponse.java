package com.svara.catalog.api;

import java.util.UUID;

public record ArtistProfileResponse(
        UUID id,
        String artistName,
        boolean verified
) {
}
