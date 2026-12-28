package com.svara.moderation.infrastructure;

import com.svara.moderation.domain.ArtistSubmissionEntity;
import com.svara.moderation.domain.SubmissionStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArtistSubmissionRepository extends JpaRepository<ArtistSubmissionEntity, UUID> {
    @Query("""
            SELECT submission FROM ArtistSubmissionEntity submission
            JOIN FETCH submission.artist artist
            JOIN FETCH submission.song song
            JOIN FETCH song.license
            WHERE artist.user.id = :userId
            ORDER BY submission.submittedAt DESC
            """)
    List<ArtistSubmissionEntity> findByArtistUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT submission FROM ArtistSubmissionEntity submission
            JOIN FETCH submission.artist artist
            JOIN FETCH submission.song song
            JOIN FETCH song.license
            WHERE submission.status = :status
            ORDER BY submission.submittedAt ASC
            """)
    List<ArtistSubmissionEntity> findByStatusWithDetails(@Param("status") SubmissionStatus status);

    @Query("""
            SELECT submission FROM ArtistSubmissionEntity submission
            JOIN FETCH submission.artist artist
            JOIN FETCH submission.song song
            JOIN FETCH song.license
            WHERE submission.id = :id
            """)
    Optional<ArtistSubmissionEntity> findWithDetailsById(@Param("id") UUID id);

    @Modifying
    @Query("DELETE FROM ArtistSubmissionEntity submission WHERE submission.song.id = :songId")
    void deleteBySongId(@Param("songId") UUID songId);
}
