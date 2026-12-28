package com.svara.artist.application;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

import com.svara.artist.api.SubmitSongRequest;
import com.svara.catalog.domain.ArtistEntity;
import com.svara.catalog.domain.SongEntity;
import com.svara.catalog.infrastructure.ArtistRepository;
import com.svara.catalog.infrastructure.SongRepository;
import com.svara.identity.domain.UserEntity;
import com.svara.identity.domain.UserRole;
import com.svara.identity.infrastructure.UserRepository;
import com.svara.license.domain.LicenseType;
import com.svara.license.domain.MusicLicenseEntity;
import com.svara.moderation.application.SubmissionMapper;
import com.svara.moderation.domain.ArtistSubmissionEntity;
import com.svara.moderation.infrastructure.ArtistSubmissionRepository;
import com.svara.upload.AudioStorageService;
import jakarta.persistence.EntityManager;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class ArtistSubmissionServiceTest {
    @Mock
    private ArtistRepository artistRepository;
    @Mock
    private SongRepository songRepository;
    @Mock
    private ArtistSubmissionRepository submissionRepository;
    @Mock
    private EntityManager entityManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AudioStorageService audioStorageService;
    @Mock
    private SubmissionMapper submissionMapper;
    @Mock
    private PlatformTransactionManager transactionManager;

    private ArtistSubmissionService service;

    @BeforeEach
    void setUp() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        service = new ArtistSubmissionService(
                artistRepository,
                songRepository,
                submissionRepository,
                entityManager,
                userRepository,
                audioStorageService,
                submissionMapper,
                transactionManager
        );
    }

    @Test
    void persistsLicenseInstanceReferencedBySongBeforeSavingSubmission() {
        UUID userId = UUID.randomUUID();
        UserEntity user = new UserEntity(userId, "artist", "artist@example.com", "hash", UserRole.ARTIST, "Artist");
        MultipartFile file = org.mockito.Mockito.mock(MultipartFile.class);
        when(audioStorageService.store(file)).thenReturn(new AudioStorageService.StoredAudio(
                "audio.mp3", Path.of("audio.mp3"), 2048, "audio/mpeg"
        ));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(artistRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(artistRepository.saveAndFlush(any(ArtistEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(songRepository.saveAndFlush(any(SongEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.saveAndFlush(any(ArtistSubmissionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.submit(userId, new SubmitSongRequest(
                "Song",
                "Artist",
                "Folk",
                "English",
                LicenseType.ARTIST_OWNED,
                "Artist",
                "Original recording",
                "https://example.com/rights",
                true
        ), file);

        ArgumentCaptor<MusicLicenseEntity> licenseCaptor = ArgumentCaptor.forClass(MusicLicenseEntity.class);
        ArgumentCaptor<ArtistSubmissionEntity> submissionCaptor =
                ArgumentCaptor.forClass(ArtistSubmissionEntity.class);
        InOrder persistenceOrder = inOrder(entityManager, submissionRepository);
        persistenceOrder.verify(entityManager).persist(licenseCaptor.capture());
        persistenceOrder.verify(submissionRepository).saveAndFlush(submissionCaptor.capture());

        SongEntity song = submissionCaptor.getValue().getSong();
        assertSame(licenseCaptor.getValue(), song.getLicense());
    }
}
