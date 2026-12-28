package com.svara.moderation.application;

import com.svara.catalog.api.ArtistSubmissionResponse;
import com.svara.moderation.domain.ArtistSubmissionEntity;
import org.springframework.stereotype.Component;

@Component
public class SubmissionMapper {
    public ArtistSubmissionResponse toResponse(ArtistSubmissionEntity submission) {
        var song = submission.getSong();
        var license = song.getLicense();
        return new ArtistSubmissionResponse(
                submission.getId(),
                song.getId(),
                song.getTitle(),
                submission.getArtist().getArtistName(),
                submission.getStatus().name(),
                license.getLicenseType().name(),
                license.getRightsHolder(),
                license.getAttributionText(),
                license.getProofUrl(),
                submission.getAdminRemarks(),
                submission.getSubmittedAt(),
                submission.getReviewedAt()
        );
    }
}
