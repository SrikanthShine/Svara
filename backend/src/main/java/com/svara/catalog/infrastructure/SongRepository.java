package com.svara.catalog.infrastructure;

import com.svara.catalog.domain.SongEntity;
import com.svara.catalog.domain.SongStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SongRepository extends JpaRepository<SongEntity, UUID> {
    @Query(
            value = """
                    SELECT s FROM SongEntity s
                    JOIN FETCH s.artist a
                    JOIN FETCH s.license l
                    WHERE s.status = :status
                      AND s.deletedAt IS NULL
                      AND l.streamingAllowed = true
                      AND l.effectiveAt <= :now
                      AND (l.expiryAt IS NULL OR l.expiryAt > :now)
                    """,
            countQuery = """
                    SELECT COUNT(s) FROM SongEntity s
                    JOIN s.artist a
                    JOIN s.license l
                    WHERE s.status = :status
                      AND s.deletedAt IS NULL
                      AND l.streamingAllowed = true
                      AND l.effectiveAt <= :now
                      AND (l.expiryAt IS NULL OR l.expiryAt > :now)
                    """
    )
    Page<SongEntity> findPublicSongs(
            @Param("status") SongStatus status,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT s FROM SongEntity s
                    JOIN FETCH s.artist a
                    JOIN FETCH s.license l
                    WHERE s.status = :status
                      AND s.deletedAt IS NULL
                      AND l.streamingAllowed = true
                      AND l.effectiveAt <= :now
                      AND (l.expiryAt IS NULL OR l.expiryAt > :now)
                      AND (LOWER(s.title) LIKE LOWER(:query)
                           OR LOWER(a.artistName) LIKE LOWER(:query))
                    """,
            countQuery = """
                    SELECT COUNT(s) FROM SongEntity s
                    JOIN s.artist a
                    JOIN s.license l
                    WHERE s.status = :status
                      AND s.deletedAt IS NULL
                      AND l.streamingAllowed = true
                      AND l.effectiveAt <= :now
                      AND (l.expiryAt IS NULL OR l.expiryAt > :now)
                      AND (LOWER(s.title) LIKE LOWER(:query)
                           OR LOWER(a.artistName) LIKE LOWER(:query))
                    """
    )
    Page<SongEntity> findPublicSongs(
            @Param("status") SongStatus status,
            @Param("now") Instant now,
            @Param("query") String query,
            Pageable pageable
    );

    @Query("""
            SELECT s FROM SongEntity s
            JOIN FETCH s.artist
            JOIN FETCH s.license l
            WHERE s.id = :id
              AND s.status = :status
              AND s.deletedAt IS NULL
              AND l.streamingAllowed = true
              AND l.effectiveAt <= :now
              AND (l.expiryAt IS NULL OR l.expiryAt > :now)
            """)
    Optional<SongEntity> findPlayableSong(
            @Param("id") UUID id,
            @Param("status") SongStatus status,
            @Param("now") Instant now
    );

    @Query("""
            SELECT DISTINCT s FROM SongEntity s
            JOIN FETCH s.artist
            LEFT JOIN FETCH s.license
            ORDER BY s.createdAt DESC
            """)
    java.util.List<SongEntity> findAllForAdmin();

    @Query("""
            SELECT s FROM SongEntity s
            JOIN FETCH s.artist
            LEFT JOIN FETCH s.license
            WHERE s.id = :id
            """)
    Optional<SongEntity> findWithDetailsById(@Param("id") UUID id);
}
