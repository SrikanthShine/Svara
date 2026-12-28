package com.svara.moderation.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewSubmissionRequest(
        @NotBlank @Size(max = 2000) String remarks
) {
}
