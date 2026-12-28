package com.svara.identity.api;

import java.util.List;

public record ListeningPreferencesResponse(
        List<String> preferredGenres,
        List<String> preferredLanguages,
        Integer dailyListeningLimitSeconds,
        boolean remindersEnabled
) {
}
