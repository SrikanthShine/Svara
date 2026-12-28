package com.svara.upload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.svara.common.exception.ApiException;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

class AudioStorageServiceTest {
    @TempDir
    java.nio.file.Path temporaryDirectory;

    @Test
    void storesValidMp3UnderGeneratedKey() throws Exception {
        AudioStorageService storage = storage(localProperties(4096), null);
        MockMultipartFile file = mp3File();

        AudioStorageService.StoredAudio stored = storage.store(file);

        assertThat(stored.key()).matches("[0-9a-f-]{36}\\.mp3");
        assertThat(Files.readAllBytes(temporaryDirectory.resolve(stored.key()))).containsExactly(file.getBytes());
    }

    @Test
    void storesAndRangeReadsAudioFromSupabase() throws Exception {
        S3Client s3Client = org.mockito.Mockito.mock(S3Client.class);
        AudioStorageProperties properties = new AudioStorageProperties();
        properties.setStorageProvider(AudioStorageProperties.StorageProvider.SUPABASE);
        properties.setBucket("audio");
        byte[] audio = mp3File().getBytes();
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());
        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenReturn(HeadObjectResponse.builder()
                        .contentLength((long) audio.length)
                        .eTag("\"audio-etag\"")
                        .lastModified(Instant.parse("2026-01-01T00:00:00Z"))
                        .build());
        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenReturn(new ResponseInputStream<>(
                        GetObjectResponse.builder().build(),
                        AbortableInputStream.create(new ByteArrayInputStream(Arrays.copyOfRange(audio, 2, 5)))
                ));
        AudioStorageService storage = storage(properties, s3Client);

        AudioStorageService.StoredAudio stored = storage.store(mp3File());

        assertThat(storage.getMetadata(stored.key()).size()).isEqualTo(audio.length);
        assertThat(storage.getMetadata(stored.key()).eTag()).isEqualTo("\"audio-etag\"");
        try (var range = storage.openRange(stored.key(), 2, 4)) {
            assertThat(range.readAllBytes()).containsExactly(audio[2], audio[3], audio[4]);
        }
        verify(s3Client).getObject(org.mockito.ArgumentMatchers.argThat(
                (GetObjectRequest request) -> request.range().equals("bytes=2-4")
        ));
        storage.delete(stored.key());
        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void reportsMissingSupabaseAudioAsNotFound() {
        S3Client s3Client = org.mockito.Mockito.mock(S3Client.class);
        AudioStorageProperties properties = new AudioStorageProperties();
        properties.setStorageProvider(AudioStorageProperties.StorageProvider.SUPABASE);
        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenThrow(S3Exception.builder().statusCode(404).message("Not Found").build());
        AudioStorageService storage = storage(properties, s3Client);

        assertThatThrownBy(() -> storage.getMetadata("missing.mp3"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Audio file was not found");
    }

    @Test
    void rejectsWrongMimeAndOversizedAudio() {
        AudioStorageService storage = storage(localProperties(1024), null);
        MockMultipartFile invalid = new MockMultipartFile("file", "not-music.txt", "text/plain", new byte[] {'I', 'D', '3'});
        MockMultipartFile oversized = new MockMultipartFile("file", "large.mp3", "audio/mpeg", new byte[2048]);

        assertThatThrownBy(() -> storage.store(invalid))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Only MP3");
        assertThatThrownBy(() -> storage.store(oversized))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("size limit");
    }

    @Test
    void rejectsMimeValidFilesWithoutMp3Signature() {
        AudioStorageService storage = storage(localProperties(4096), null);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "wrong.mp3",
                "audio/mpeg",
                new byte[] {'I', 'D', '3', 4, 0, 0, 0, 0, 0, 0}
        );

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("not a valid MP3");
    }

    private MockMultipartFile mp3File() {
        return new MockMultipartFile(
                "file",
                "song.mp3",
                "audio/mpeg",
                new byte[] {'I', 'D', '3', 4, 0, 0, 0, 0, 0, 0, (byte) 0xFF, (byte) 0xFB, (byte) 0x90, 0x64}
        );
    }

    private AudioStorageProperties localProperties(long maxUploadBytes) {
        AudioStorageProperties properties = new AudioStorageProperties();
        properties.setStorageDirectory(temporaryDirectory);
        properties.setMaxUploadBytes(maxUploadBytes);
        return properties;
    }

    private AudioStorageService storage(AudioStorageProperties properties, S3Client s3Client) {
        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        if (s3Client != null) {
            beanFactory.addBean("audioS3Client", s3Client);
        }
        ObjectProvider<S3Client> clientProvider = beanFactory.getBeanProvider(S3Client.class);
        return new AudioStorageService(properties, clientProvider);
    }
}
