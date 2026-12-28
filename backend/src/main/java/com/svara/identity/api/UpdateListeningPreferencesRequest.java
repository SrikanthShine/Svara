package com.svara.identity.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateListeningPreferencesRequest(
        @NotNull @Size(max = 20) List<@NotNull @Size(max = 80) String> preferredGenres,
        @NotNull @Size(max = 20) List<@NotNull @Size(max = 80) String> preferredLanguages,
        @Min(60) @Max(86400) Integer dailyListeningLimitSeconds,
        @NotNull Boolean remindersEnabled
) {
}
