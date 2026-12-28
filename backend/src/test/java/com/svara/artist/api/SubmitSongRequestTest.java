package com.svara.artist.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.svara.license.domain.LicenseType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SubmitSongRequestTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void requiresRightsConfirmationAndHttpsEvidence() {
        SubmitSongRequest request = new SubmitSongRequest(
                "Song",
                "Artist",
                "Folk",
                "English",
                LicenseType.ARTIST_OWNED,
                "Artist",
                "Original recording",
                "http://example.com/rights",
                false
        );

        Set<String> invalidProperties = validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertThat(invalidProperties).contains("rightsConfirmed", "licenseProofUrl");
    }
}
