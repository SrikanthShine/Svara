package com.svara.moderation.application;

import com.svara.catalog.api.ArtistSubmissionResponse;
import com.svara.catalog.domain.SongStatus;
import com.svara.common.exception.ApiException;
import com.svara.license.infrastructure.MusicLicenseRepository;
import com.svara.moderation.domain.SubmissionStatus;
import com.svara.moderation.infrastructure.ArtistSubmissionRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminModerationService {
    private final ArtistSubmissionRepository submissionRepository;
    private final MusicLicenseRepository licenseRepository;
    private final SubmissionMapper submissionMapper;

    public AdminModerationService(
            ArtistSubmissionRepository submissionRepository,
            MusicLicenseRepository licenseRepository,
            SubmissionMapper submissionMapper
    ) {
        this.submissionRepository = submissionRepository;
        this.licenseRepository = licenseRepository;
        this.submissionMapper = submissionMapper;
    }

    @Transactional(readOnly = true)
    public List<ArtistSubmissionResponse> getPendingSubmissions() {
        return submissionRepository.findByStatusWithDetails(SubmissionStatus.PENDING)
                .stream()
                .map(submissionMapper::toResponse)
                .toList();
    }

    @Transactional
    public ArtistSubmissionResponse approve(UUID submissionId, UUID reviewerId) {
        var submission = getPendingSubmission(submissionId);
        Instant reviewedAt = Instant.now();
        var license = submission.getSong().getLicense();
        if (!license.isStreamingAllowed()
                || license.getEffectiveAt().isAfter(reviewedAt)
                || (license.getExpiryAt() != null && !license.getExpiryAt().isAfter(reviewedAt))) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "LICENSE_NOT_STREAMABLE",
                    "The current license does not permit streaming"
            );
        }
        submission.review(SubmissionStatus.APPROVED, null, reviewerId, reviewedAt);
        submission.getSong().setStatus(SongStatus.APPROVED);
        license.markReviewed(reviewerId, reviewedAt);
        submissionRepository.save(submission);
        licenseRepository.save(license);
        return submissionMapper.toResponse(submission);
    }

    @Transactional
    public ArtistSubmissionResponse reject(UUID submissionId, UUID reviewerId, String remarks) {
        var submission = getPendingSubmission(submissionId);
        Instant reviewedAt = Instant.now();
        submission.review(SubmissionStatus.REJECTED, remarks.trim(), reviewerId, reviewedAt);
        submission.getSong().setStatus(SongStatus.REJECTED);
        var license = submission.getSong().getLicense();
        license.markReviewed(reviewerId, reviewedAt);
        submissionRepository.save(submission);
        licenseRepository.save(license);
        return submissionMapper.toResponse(submission);
    }

    private com.svara.moderation.domain.ArtistSubmissionEntity getPendingSubmission(UUID id) {
        var submission = submissionRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "SUBMISSION_NOT_FOUND",
                        "Submission was not found"
                ));
        if (submission.getStatus() != SubmissionStatus.PENDING) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SUBMISSION_STATE_CONFLICT",
                    "Only pending submissions can be reviewed"
            );
        }
        return submission;
    }
}
