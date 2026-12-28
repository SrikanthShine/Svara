package com.svara.upload;

import com.svara.common.exception.ApiException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
public class AudioStorageService {
    private static final Logger logger = LoggerFactory.getLogger(AudioStorageService.class);
    private static final String AUDIO_CONTENT_TYPE = "audio/mpeg";

    private final AudioStorageProperties properties;
    private final Path storageDirectory;
    private final long maxUploadBytes;
    private final S3Client s3Client;

    public AudioStorageService(
            AudioStorageProperties properties,
            @Qualifier("audioS3Client") ObjectProvider<S3Client> audioS3ClientProvider
    ) {
        this.properties = properties;
        this.storageDirectory = properties.getStorageDirectory().toAbsolutePath().normalize();
        this.maxUploadBytes = properties.getMaxUploadBytes();
        this.s3Client = audioS3ClientProvider.getIfAvailable();
        if (maxUploadBytes < 1024) {
            throw new IllegalStateException("Audio upload limit must be at least 1024 bytes");
        }
        if (properties.getStorageProvider() == AudioStorageProperties.StorageProvider.SUPABASE
                && s3Client == null) {
            throw new IllegalStateException("Supabase audio storage is enabled but its S3 client is unavailable");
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
        if (usesSupabase()) {
            storeInSupabase(key, file);
        } else {
            storeLocally(key, file);
        }
        return new StoredAudio(key, file.getSize(), AUDIO_CONTENT_TYPE);
    }

    public AudioMetadata getMetadata(String key) {
        if (usesSupabase()) {
            try {
                HeadObjectResponse response = s3Client.headObject(HeadObjectRequest.builder()
                        .bucket(properties.getBucket())
                        .key(key)
                        .build());
                return new AudioMetadata(response.contentLength(), response.eTag());
            } catch (S3Exception exception) {
                if (exception.statusCode() == 404) {
                    throw audioNotFound();
                }
                throw storageUnavailable();
            } catch (SdkException exception) {
                throw storageUnavailable();
            }
        }

        Path path = resolvePath(key);
        if (!Files.isRegularFile(path)) {
            throw audioNotFound();
        }
        try {
            long size = Files.size(path);
            long modifiedAt = Files.getLastModifiedTime(path).toMillis();
            return new AudioMetadata(size, "\"" + size + "-" + modifiedAt + "\"");
        } catch (IOException exception) {
            throw storageUnavailable();
        }
    }

    public InputStream openRange(String key, long start, long end) throws IOException {
        if (usesSupabase()) {
            try {
                return s3Client.getObject(GetObjectRequest.builder()
                        .bucket(properties.getBucket())
                        .key(key)
                        .range("bytes=" + start + "-" + end)
                        .build());
            } catch (S3Exception exception) {
                if (exception.statusCode() == 404) {
                    throw audioNotFound();
                }
                throw storageUnavailable();
            } catch (SdkException exception) {
                throw storageUnavailable();
            }
        }

        InputStream input = Files.newInputStream(resolvePath(key));
        try {
            input.skipNBytes(start);
            return input;
        } catch (IOException exception) {
            input.close();
            throw exception;
        }
    }

    public void delete(String key) {
        if (usesSupabase()) {
            try {
                s3Client.deleteObject(DeleteObjectRequest.builder()
                        .bucket(properties.getBucket())
                        .key(key)
                        .build());
            } catch (SdkException exception) {
                logger.error("Could not remove staged audio after a failed submission", exception);
            }
            return;
        }

        try {
            Files.deleteIfExists(resolvePath(key));
        } catch (IOException exception) {
            logger.error("Could not remove staged audio after a failed submission", exception);
        }
    }

    public void deletePermanently(String key) {
        try {
            if (usesSupabase()) {
                s3Client.deleteObject(DeleteObjectRequest.builder()
                        .bucket(properties.getBucket())
                        .key(key)
                        .build());
            } else {
                Files.deleteIfExists(resolvePath(key));
            }
        } catch (IOException | SdkException exception) {
            logger.error("Could not permanently remove audio object {}", key, exception);
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUDIO_DELETE_FAILED",
                    "Audio file could not be removed"
            );
        }
    }

    private void storeInSupabase(String key, MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(properties.getBucket())
                            .key(key)
                            .contentType(AUDIO_CONTENT_TYPE)
                            .build(),
                    RequestBody.fromInputStream(input, file.getSize())
            );
        } catch (IOException exception) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUDIO_STORAGE_UNAVAILABLE",
                    "Audio could not be stored"
            );
        } catch (SdkException exception) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUDIO_STORAGE_UNAVAILABLE",
                    "Audio could not be stored"
            );
        }
    }

    private void storeLocally(String key, MultipartFile file) {
        Path target = resolvePath(key);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target);
            }
        } catch (IOException exception) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUDIO_STORAGE_UNAVAILABLE",
                    "Audio could not be stored"
            );
        }
    }

    private boolean usesSupabase() {
        return properties.getStorageProvider() == AudioStorageProperties.StorageProvider.SUPABASE;
    }

    private Path resolvePath(String key) {
        Path path = storageDirectory.resolve(key).normalize();
        if (!path.startsWith(storageDirectory)) {
            throw new IllegalArgumentException("Invalid audio storage key");
        }
        return path;
    }

    private ApiException audioNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "AUDIO_NOT_FOUND", "Audio file was not found");
    }

    private ApiException storageUnavailable() {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "AUDIO_STORAGE_UNAVAILABLE",
                "Audio storage is unavailable"
        );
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

    public record StoredAudio(String key, long size, String contentType) {
    }

    public record AudioMetadata(long size, String eTag) {
    }
}
