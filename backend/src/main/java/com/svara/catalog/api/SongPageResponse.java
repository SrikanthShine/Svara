package com.svara.catalog.api;

import java.util.List;

public record SongPageResponse(
        List<SongResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
