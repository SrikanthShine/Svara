package com.svara.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 30)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$")
        String username,
        @NotBlank
        @Email
        @Size(max = 255)
        String email,
        @NotBlank
        @Size(min = 12, max = 72)
        String password,
        @Size(max = 100)
        String displayName,
        @Size(max = 20)
        List<@NotBlank @Size(max = 80) String> preferredGenres,
        @Size(max = 20)
        List<@NotBlank @Size(max = 80) String> preferredLanguages
) {
}
