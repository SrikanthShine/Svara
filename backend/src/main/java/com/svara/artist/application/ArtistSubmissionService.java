package com.svara.artist.application;

import com.svara.artist.api.SubmitSongRequest;
import com.svara.catalog.api.ArtistSubmissionResponse;
import com.svara.catalog.api.ArtistProfileResponse;
import com.svara.catalog.domain.ArtistEntity;
import com.svara.catalog.domain.SongEntity;
import com.svara.catalog.domain.SongStatus;
import com.svara.catalog.infrastructure.ArtistRepository;
import com.svara.catalog.infrastructure.SongRepository;
import com.svara.common.exception.ApiException;
import com.svara.identity.domain.UserEntity;
import com.svara.identity.infrastructure.UserRepository;
import com.svara.license.domain.MusicLicenseEntity;
import com.svara.moderation.application.SubmissionMapper;
import com.svara.moderation.domain.ArtistSubmissionEntity;
import com.svara.moderation.infrastructure.ArtistSubmissionRepository;
import com.svara.upload.AudioStorageService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ArtistSubmissionService {
    private final ArtistRepository artistRepository;
    private final SongRepository songRepository;
    private final ArtistSubmissionRepository submissionRepository;
    private final EntityManager entityManager;
    private final UserRepository userRepository;
    private final AudioStorageService audioStorageService;
    private final SubmissionMapper submissionMapper;
    private final TransactionTemplate transactionTemplate;

    public ArtistSubmissionService(
            ArtistRepository artistRepository,
            SongRepository songRepository,
            ArtistSubmissionRepository submissionRepository,
            EntityManager entityManager,
            UserRepository userRepository,
            AudioStorageService audioStorageService,
            SubmissionMapper submissionMapper,
            PlatformTransactionManager transactionManager
    ) {
        this.artistRepository = artistRepository;
        this.songRepository = songRepository;
        this.submissionRepository = submissionRepository;
        this.entityManager = entityManager;
        this.userRepository = userRepository;
        this.audioStorageService = audioStorageService;
        this.submissionMapper = submissionMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public ArtistSubmissionResponse submit(UUID userId, SubmitSongRequest request, MultipartFile file) {
        var storedAudio = audioStorageService.store(file);
        try {
            return transactionTemplate.execute(status -> {
                UserEntity user = userRepository.findById(userId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found"));
                ArtistEntity artist = artistRepository.findByUserId(userId)
                        .orElse(null);
                if (artist == null) {
                    artist = artistRepository.saveAndFlush(
                            new ArtistEntity(UUID.randomUUID(), user, request.artistName().trim())
                    );
                } else if (!artist.getArtistName().equalsIgnoreCase(request.artistName().trim())) {
                    throw new ApiException(
                            HttpStatus.CONFLICT,
                            "ARTIST_NAME_CONFLICT",
                            "Artist name must match the existing artist profile"
                    );
                }

                SongEntity song = songRepository.saveAndFlush(new SongEntity(
                        UUID.randomUUID(),
                        request.title().trim(),
                        artist,
                        request.genre().trim(),
                        request.language().trim(),
                        storedAudio.key(),
                        SongStatus.PENDING
                ));
                entityManager.persist(new MusicLicenseEntity(
                        UUID.randomUUID(),
                        song,
                        request.licenseType(),
                        request.rightsHolder().trim(),
                        request.attributionText().trim(),
                        request.licenseProofUrl().trim(),
                        true,
                        false,
                        Instant.now()
                ));
                ArtistSubmissionEntity submission = submissionRepository.saveAndFlush(
                        new ArtistSubmissionEntity(UUID.randomUUID(), artist, song)
                );
                return submissionMapper.toResponse(submission);
            });
        } catch (RuntimeException exception) {
            audioStorageService.delete(storedAudio.key());
            throw exception;
        }
    }

    public List<ArtistSubmissionResponse> getOwnSubmissions(UUID userId) {
        return submissionRepository.findByArtistUserId(userId)
                .stream()
                .map(submissionMapper::toResponse)
                .toList();
    }

    public ArtistProfileResponse getArtistProfile(UUID userId) {
        return artistRepository.findByUserId(userId)
                .map(artist -> new ArtistProfileResponse(artist.getId(), artist.getArtistName(), artist.isVerified()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "ARTIST_PROFILE_NOT_FOUND",
                        "Artist profile has not been created yet"
                ));
    }
}
