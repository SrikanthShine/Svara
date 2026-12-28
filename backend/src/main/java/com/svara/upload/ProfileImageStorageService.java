package com.svara.upload;

import com.svara.common.exception.ApiException;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class ProfileImageStorageService {
    private static final int MAX_IMAGE_DIMENSION = 4096;
    private static final long MAX_IMAGE_PIXELS = 16_000_000L;

    private final S3StorageProperties properties;
    private final org.springframework.beans.factory.ObjectProvider<S3Client> s3ClientProvider;

    public ProfileImageStorageService(
            S3StorageProperties properties,
            org.springframework.beans.factory.ObjectProvider<S3Client> s3ClientProvider
    ) {
        this.properties = properties;
        this.s3ClientProvider = s3ClientProvider;
    }

    public String store(UUID userId, MultipartFile file) {
        if (!properties.isEnabled()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PROFILE_IMAGE_STORAGE_UNAVAILABLE",
                    "Profile image storage is not configured"
            );
        }
        if (file.isEmpty() || file.getSize() > properties.getMaxProfileImageBytes()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PROFILE_IMAGE", "Image must be non-empty and within the configured size limit");
        }

        byte[] imageBytes;
        ImageFormat imageFormat;
        try {
            imageBytes = file.getBytes();
            imageFormat = validateImage(imageBytes);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PROFILE_IMAGE", "Image could not be read");
        }

        S3Client s3Client = s3ClientProvider.getIfAvailable();
        if (s3Client == null) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PROFILE_IMAGE_STORAGE_UNAVAILABLE",
                    "Profile image storage is not configured"
            );
        }

        String key = "profile-images/" + userId + "/" + UUID.randomUUID() + "." + imageFormat.extension();
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(properties.getBucket())
                            .key(key)
                            .contentType(imageFormat.contentType())
                            .build(),
                    RequestBody.fromBytes(imageBytes)
            );
        } catch (SdkException exception) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PROFILE_IMAGE_UPLOAD_FAILED",
                    "Profile image could not be uploaded"
            );
        }
        return key;
    }

    public String publicUrl(String key) {
        if (!properties.isEnabled() || !StringUtils.hasText(properties.getPublicBaseUrl())) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PROFILE_IMAGE_STORAGE_UNAVAILABLE",
                    "Profile image storage is not configured"
            );
        }
        String encodedKey = java.util.Arrays.stream(key.split("/"))
                .map(segment -> URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20"))
                .collect(java.util.stream.Collectors.joining("/"));
        return properties.getPublicBaseUrl().replaceAll("/+$", "") + "/" + encodedKey;
    }

    private ImageFormat validateImage(byte[] bytes) throws IOException {
        try (ImageInputStream imageInput = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (imageInput == null) {
                throw invalidImage();
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw invalidImage();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION
                        || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw invalidImage();
                }
                BufferedImage decoded = reader.read(0);
                if (decoded == null) {
                    throw invalidImage();
                }
                return switch (format) {
                    case "jpeg", "jpg" -> new ImageFormat("jpg", "image/jpeg");
                    case "png" -> new ImageFormat("png", "image/png");
                    default -> throw invalidImage();
                };
            } finally {
                reader.dispose();
            }
        } catch (IllegalArgumentException exception) {
            throw invalidImage();
        }
    }

    private ApiException invalidImage() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE_IMAGE",
                "Only valid JPEG or PNG images up to 4096 by 4096 pixels are accepted"
        );
    }

    private record ImageFormat(String extension, String contentType) {
    }
}
