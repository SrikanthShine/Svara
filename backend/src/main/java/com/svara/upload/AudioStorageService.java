package com.svara.upload;

import com.svara.common.exception.ApiException;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AudioStorageService {
    private static final Logger logger = LoggerFactory.getLogger(AudioStorageService.class);
    private static final String AUDIO_CONTENT_TYPE = "audio/mpeg";

    private final Path storageDirectory;
    private final long maxUploadBytes;

    public AudioStorageService(AudioStorageProperties properties) {
        this.storageDirectory = properties.getStorageDirectory().toAbsolutePath().normalize();
        this.maxUploadBytes = properties.getMaxUploadBytes();
        if (maxUploadBytes < 1024) {
            throw new IllegalStateException("Audio upload limit must be at least 1024 bytes");
        }
    }

    public StoredAudio store(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > maxUploadBytes) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_AUDIO_UPLOAD",
                    "Audio file must be non-empty and within the configured size limit"
            );
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.toLowerCase(Locale.ROOT).startsWith(AUDIO_CONTENT_TYPE)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_AUDIO_UPLOAD", "Only MP3 audio files are accepted");
        }

        try (InputStream input = file.getInputStream()) {
            if (!hasMp3Frame(input, file.getSize())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_AUDIO_UPLOAD", "The uploaded file is not a valid MP3");
            }
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_AUDIO_UPLOAD", "Audio file could not be read");
        }

        String key = UUID.randomUUID() + ".mp3";
        Path target = resolvePath(key);
        try {
            Files.createDirectories(storageDirectory);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target);
            }
            return new StoredAudio(key, target, file.getSize(), AUDIO_CONTENT_TYPE);
        } catch (IOException exception) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUDIO_STORAGE_UNAVAILABLE",
                    "Audio could not be stored"
            );
        }
    }

    public Path resolve(String key) {
        Path path = resolvePath(key);
        if (!Files.isRegularFile(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "AUDIO_NOT_FOUND", "Audio file was not found");
        }
        return path;
    }

    public void delete(String key) {
        try {
            Files.deleteIfExists(resolvePath(key));
        } catch (IOException exception) {
            logger.error("Could not remove staged audio after a failed submission", exception);
        }
    }

    private Path resolvePath(String key) {
        Path path = storageDirectory.resolve(key).normalize();
        if (!path.startsWith(storageDirectory)) {
            throw new IllegalArgumentException("Invalid audio storage key");
        }
        return path;
    }

    private boolean hasMp3Frame(InputStream input, long fileSize) throws IOException {
        byte[] header = input.readNBytes(10);
        boolean hasId3Tag = header.length >= 3
                && header[0] == 'I'
                && header[1] == 'D'
                && header[2] == '3';
        ByteArrayOutputStream sample = new ByteArrayOutputStream();
        if (hasId3Tag) {
            if (header.length < 10) {
                return false;
            }
            long tagSize = ((long) (header[6] & 0x7F) << 21)
                    | ((long) (header[7] & 0x7F) << 14)
                    | ((long) (header[8] & 0x7F) << 7)
                    | (header[9] & 0x7F);
            if (tagSize > fileSize - header.length) {
                return false;
            }
            input.skipNBytes(tagSize);
        } else {
            sample.write(header);
        }
        sample.write(input.readNBytes(64 * 1024));
        byte[] bytes = sample.toByteArray();
        for (int index = 0; index <= bytes.length - 4; index++) {
            int first = bytes[index] & 0xFF;
            int second = bytes[index + 1] & 0xFF;
            int third = bytes[index + 2] & 0xFF;
            if (first == 0xFF
                    && (second & 0xE0) == 0xE0
                    && ((second >> 3) & 0x03) != 0x01
                    && ((second >> 1) & 0x03) != 0
                    && ((third >> 4) & 0x0F) != 0
                    && ((third >> 4) & 0x0F) != 0x0F
                    && ((third >> 2) & 0x03) != 0x03) {
                return true;
            }
        }
        return false;
    }

    public record StoredAudio(String key, Path path, long size, String contentType) {
    }
}
