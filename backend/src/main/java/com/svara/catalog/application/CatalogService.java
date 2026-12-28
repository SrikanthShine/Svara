package com.svara.catalog.application;

import com.svara.catalog.api.SongPageResponse;
import com.svara.catalog.api.SongResponse;
import com.svara.catalog.domain.SongEntity;
import com.svara.catalog.domain.SongStatus;
import com.svara.catalog.infrastructure.SongRepository;
import com.svara.common.exception.ApiException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CatalogService {
    private final SongRepository songRepository;

    public CatalogService(SongRepository songRepository) {
        this.songRepository = songRepository;
    }

    @Transactional(readOnly = true)
    public SongPageResponse getSongs(String search, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Page must be non-negative and size must be between 1 and 100");
        }
        if (search != null && search.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEARCH_QUERY", "Search query must be at most 100 characters");
        }
        String query = StringUtils.hasText(search) ? "%" + search.trim() + "%" : null;
        Page<SongEntity> songs = query == null
                ? songRepository.findPublicSongs(
                        SongStatus.APPROVED,
                        Instant.now(),
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
                )
                : songRepository.findPublicSongs(
                        SongStatus.APPROVED,
                        Instant.now(),
                        query,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
                );
        return new SongPageResponse(
                songs.getContent().stream().map(this::toResponse).toList(),
                songs.getNumber(),
                songs.getSize(),
                songs.getTotalElements(),
                songs.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public SongResponse getSong(UUID id) {
        return songRepository.findPlayableSong(id, SongStatus.APPROVED, Instant.now())
                .map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SONG_NOT_FOUND", "Song was not found"));
    }

    @Transactional(readOnly = true)
    public SongEntity getPlayableSongEntity(UUID id) {
        return songRepository.findPlayableSong(id, SongStatus.APPROVED, Instant.now())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SONG_NOT_FOUND", "Song is not available for playback"));
    }

    public SongResponse toResponse(SongEntity song) {
        var license = song.getLicense();
        return new SongResponse(
                song.getId(),
                song.getTitle(),
                song.getArtist().getArtistName(),
                song.getGenre(),
                song.getLanguage(),
                song.getDurationSeconds(),
                license.getLicenseType().name(),
                license.getRightsHolder(),
                license.getAttributionText(),
                license.getProofUrl(),
                "/api/v1/stream/" + song.getId(),
                song.getCreatedAt()
        );
    }
}
