package com.svara.moderation.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.svara.catalog.domain.SongEntity;
import com.svara.catalog.infrastructure.SongRepository;
import com.svara.common.exception.ApiException;
import com.svara.license.infrastructure.MusicLicenseRepository;
import com.svara.moderation.infrastructure.ArtistSubmissionRepository;
import com.svara.upload.AudioStorageService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdminSongManagementServiceTest {
    private final SongRepository songRepository = mock(SongRepository.class);
    private final ArtistSubmissionRepository submissionRepository = mock(ArtistSubmissionRepository.class);
    private final MusicLicenseRepository licenseRepository = mock(MusicLicenseRepository.class);
    private final AudioStorageService audioStorageService = mock(AudioStorageService.class);
    private final AdminSongManagementService service = new AdminSongManagementService(
            songRepository,
            submissionRepository,
            licenseRepository,
            audioStorageService
    );

    @Test
    void deletesSongAndDependentRecordsBeforeRemovingStoredAudio() {
        UUID songId = UUID.randomUUID();
        SongEntity song = mock(SongEntity.class);
        when(songRepository.findWithDetailsById(songId)).thenReturn(Optional.of(song));
        when(song.getAudioStorageKey()).thenReturn("track.mp3");

        service.deleteSong(songId);

        var order = inOrder(submissionRepository, licenseRepository, songRepository, audioStorageService);
        order.verify(submissionRepository).deleteBySongId(songId);
        order.verify(licenseRepository).deleteBySongId(songId);
        order.verify(songRepository).delete(song);
        order.verify(songRepository).flush();
        order.verify(audioStorageService).deletePermanently("track.mp3");
    }

    @Test
    void deletesCuratedSongWithoutTryingToRemoveExternalAudio() {
        UUID songId = UUID.randomUUID();
        SongEntity song = mock(SongEntity.class);
        when(songRepository.findWithDetailsById(songId)).thenReturn(Optional.of(song));
        when(song.getAudioStorageKey()).thenReturn(null);

        service.deleteSong(songId);

        verify(audioStorageService, never()).deletePermanently(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void missingSongReturnsNotFoundWithoutDeletingAnything() {
        UUID songId = UUID.randomUUID();
        when(songRepository.findWithDetailsById(songId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteSong(songId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Song was not found");

        verify(submissionRepository, never()).deleteBySongId(songId);
        verify(licenseRepository, never()).deleteBySongId(songId);
    }
}
