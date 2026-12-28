package com.svara.moderation.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import com.svara.catalog.domain.SongEntity;
import com.svara.catalog.domain.SongStatus;
import com.svara.common.exception.ApiException;
import com.svara.license.domain.MusicLicenseEntity;
import com.svara.moderation.domain.ArtistSubmissionEntity;
import com.svara.moderation.domain.SubmissionStatus;
import com.svara.moderation.infrastructure.ArtistSubmissionRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AdminModerationServiceTest {
    private final ArtistSubmissionRepository submissionRepository = mock(ArtistSubmissionRepository.class);
    private final com.svara.license.infrastructure.MusicLicenseRepository licenseRepository =
            mock(com.svara.license.infrastructure.MusicLicenseRepository.class);
    private final SubmissionMapper submissionMapper = mock(SubmissionMapper.class);
    private final AdminModerationService service =
            new AdminModerationService(submissionRepository, licenseRepository, submissionMapper);

    @Test
    void approvalMakesSongPublicAndRecordsLicenseReview() {
        UUID submissionId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        ArtistSubmissionEntity submission = mock(ArtistSubmissionEntity.class);
        SongEntity song = mock(SongEntity.class);
        MusicLicenseEntity license = mock(MusicLicenseEntity.class);
        when(submissionRepository.findWithDetailsById(submissionId)).thenReturn(Optional.of(submission));
        when(submission.getStatus()).thenReturn(SubmissionStatus.PENDING);
        when(submission.getSong()).thenReturn(song);
        when(song.getLicense()).thenReturn(license);
        when(license.isStreamingAllowed()).thenReturn(true);
        when(license.getEffectiveAt()).thenReturn(java.time.Instant.now().minusSeconds(10));

        service.approve(submissionId, reviewerId);

        verify(submission).review(eq(SubmissionStatus.APPROVED), isNull(), eq(reviewerId), any());
        verify(song).setStatus(SongStatus.APPROVED);
        verify(license).markReviewed(eq(reviewerId), any());
        verify(submissionRepository).save(submission);
        verify(licenseRepository).save(license);
    }

    @Test
    void cannotApproveSubmissionWithoutActiveStreamingRights() {
        UUID submissionId = UUID.randomUUID();
        ArtistSubmissionEntity submission = mock(ArtistSubmissionEntity.class);
        SongEntity song = mock(SongEntity.class);
        MusicLicenseEntity license = mock(MusicLicenseEntity.class);
        when(submissionRepository.findWithDetailsById(submissionId)).thenReturn(Optional.of(submission));
        when(submission.getStatus()).thenReturn(SubmissionStatus.PENDING);
        when(submission.getSong()).thenReturn(song);
        when(song.getLicense()).thenReturn(license);
        when(license.isStreamingAllowed()).thenReturn(false);

        assertThatThrownBy(() -> service.approve(submissionId, UUID.randomUUID()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("does not permit streaming");
        verify(submissionRepository, never()).save(submission);
        verify(song, never()).setStatus(SongStatus.APPROVED);
    }

    @Test
    void alreadyReviewedSubmissionCannotTransitionAgain() {
        UUID submissionId = UUID.randomUUID();
        ArtistSubmissionEntity submission = mock(ArtistSubmissionEntity.class);
        when(submissionRepository.findWithDetailsById(submissionId)).thenReturn(Optional.of(submission));
        when(submission.getStatus()).thenReturn(SubmissionStatus.REJECTED);

        assertThatThrownBy(() -> service.approve(submissionId, UUID.randomUUID()))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    org.assertj.core.api.Assertions.assertThat(apiException.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    org.assertj.core.api.Assertions.assertThat(apiException.getCode()).isEqualTo("SUBMISSION_STATE_CONFLICT");
                });
    }
}
