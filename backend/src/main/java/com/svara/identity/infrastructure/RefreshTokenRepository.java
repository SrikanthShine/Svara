package com.svara.identity.infrastructure;

import com.svara.identity.domain.RefreshTokenEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {
    Optional<RefreshTokenEntity> findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
            String tokenHash,
            Instant now
    );

    @Modifying
    @Query("""
            update RefreshTokenEntity token
            set token.revokedAt = :now, token.replacedByTokenHash = :replacementHash
            where token.tokenHash = :tokenHash and token.revokedAt is null and token.expiresAt > :now
            """)
    int revokeIfActive(
            @Param("tokenHash") String tokenHash,
            @Param("now") Instant now,
            @Param("replacementHash") String replacementHash
    );

    @Modifying
    @Query("""
            update RefreshTokenEntity token
            set token.revokedAt = :now
            where token.user.id = :userId and token.revokedAt is null
            """)
    int revokeAllForUser(@Param("userId") UUID userId, @Param("now") Instant now);

    @Modifying
    @Query("""
            update RefreshTokenEntity token
            set token.revokedAt = :now
            where token.tokenHash = :tokenHash and token.revokedAt is null
            """)
    int revokeByHash(@Param("tokenHash") String tokenHash, @Param("now") Instant now);
}
