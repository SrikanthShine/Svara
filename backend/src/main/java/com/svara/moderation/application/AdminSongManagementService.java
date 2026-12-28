package com.svara.moderation.application;

import com.svara.common.exception.ApiException;
import com.svara.catalog.infrastructure.SongRepository;
import com.svara.license.infrastructure.MusicLicenseRepository;
import com.svara.moderation.api.AdminSongResponse;
import com.svara.moderation.infrastructure.ArtistSubmissionRepository;
import com.svara.upload.AudioStorageService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminSongManagementService {
    private final SongRepository songRepository;
    private final ArtistSubmissionRepository submissionRepository;
    private final MusicLicenseRepository licenseRepository;
    private final AudioStorageService audioStorageService;

    public AdminSongManagementService(
            SongRepository songRepository,
            ArtistSubmissionRepository submissionRepository,
            MusicLicenseRepository licenseRepository,
            AudioStorageService audioStorageService
    ) {
        this.songRepository = songRepository;
        this.submissionRepository = submissionRepository;
        this.licenseRepository = licenseRepository;
        this.audioStorageService = audioStorageService;
    }

    @Transactional(readOnly = true)
    public List<AdminSongResponse> getSongs() {
        return songRepository.findAllForAdmin()
                .stream()
                .map(song -> new AdminSongResponse(
                        song.getId(),
                        song.getTitle(),
                        song.getArtist().getArtistName(),
                        song.getStatus(),
                        song.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public void deleteSong(UUID songId) {
        var song = songRepository.findWithDetailsById(songId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "SONG_NOT_FOUND",
                        "Song was not found"
                ));
        String audioStorageKey = song.getAudioStorageKey();

        submissionRepository.deleteBySongId(songId);
        licenseRepository.deleteBySongId(songId);
        songRepository.delete(song);
        songRepository.flush();

        if (audioStorageKey != null) {
            audioStorageService.deletePermanently(audioStorageKey);
        }
    }
}
