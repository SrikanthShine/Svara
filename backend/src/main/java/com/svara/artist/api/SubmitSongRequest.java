package com.svara.artist.api;

import com.svara.license.domain.LicenseType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SubmitSongRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 150) String artistName,
        @NotBlank @Size(max = 100) String genre,
        @NotBlank @Size(max = 100) String language,
        @NotNull LicenseType licenseType,
        @NotBlank @Size(max = 255) String rightsHolder,
        @NotBlank @Size(max = 2000) String attributionText,
        @NotBlank
        @Pattern(regexp = "https://\\S+", message = "must be an HTTPS rights-evidence URL")
        @Size(max = 1024) String licenseProofUrl,
        boolean rightsConfirmed
) {
    @AssertTrue(message = "rights must be confirmed before submission")
    public boolean isRightsConfirmed() {
        return rightsConfirmed;
    }
}
