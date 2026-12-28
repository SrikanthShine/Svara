package com.svara.upload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.svara.common.exception.ApiException;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class AudioStorageServiceTest {
    @TempDir
    java.nio.file.Path temporaryDirectory;

    @Test
    void storesValidMp3UnderGeneratedKey() throws Exception {
        AudioStorageService storage = storage(4096);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "song.mp3",
                "audio/mpeg",
                new byte[] {'I', 'D', '3', 4, 0, 0, 0, 0, 0, 0, (byte) 0xFF, (byte) 0xFB, (byte) 0x90, 0x64}
        );

        AudioStorageService.StoredAudio stored = storage.store(file);

        assertThat(stored.key()).matches("[0-9a-f-]{36}\\.mp3");
        assertThat(Files.readAllBytes(stored.path())).containsExactly(
                'I', 'D', '3', (byte) 4, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                (byte) 0, (byte) 0, (byte) 0xFF, (byte) 0xFB, (byte) 0x90, (byte) 0x64
        );
    }

    @Test
    void rejectsWrongMimeAndOversizedAudio() {
        AudioStorageService storage = storage(1024);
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
        AudioStorageService storage = storage(4096);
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

    private AudioStorageService storage(long maxUploadBytes) {
        AudioStorageProperties properties = new AudioStorageProperties();
        properties.setStorageDirectory(temporaryDirectory);
        properties.setMaxUploadBytes(maxUploadBytes);
        return new AudioStorageService(properties);
    }
}
