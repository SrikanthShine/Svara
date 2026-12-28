package com.svara.streaming.application;

import com.svara.catalog.application.CatalogService;
import com.svara.common.exception.ApiException;
import com.svara.upload.AudioStorageService;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class StreamingService {
    private final CatalogService catalogService;
    private final AudioStorageService audioStorageService;

    public StreamingService(CatalogService catalogService, AudioStorageService audioStorageService) {
        this.catalogService = catalogService;
        this.audioStorageService = audioStorageService;
    }

    public StreamTarget getTarget(java.util.UUID songId) {
        var song = catalogService.getPlayableSongEntity(songId);
        if (song.getExternalAudioUrl() != null) {
            URI externalUrl = URI.create(song.getExternalAudioUrl());
            if (!"https".equalsIgnoreCase(externalUrl.getScheme())) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AUDIO_SOURCE_UNAVAILABLE", "Audio source is unavailable");
            }
            return new StreamTarget(externalUrl, null, null);
        }
        String audioKey = song.getAudioStorageKey();
        return new StreamTarget(null, audioKey, audioStorageService.getMetadata(audioKey));
    }

    public InputStream openRange(String audioKey, long start, long end) throws IOException {
        return audioStorageService.openRange(audioKey, start, end);
    }

    public record StreamTarget(
            URI redirectUrl,
            String audioKey,
            AudioStorageService.AudioMetadata audioMetadata
    ) {
    }
}
