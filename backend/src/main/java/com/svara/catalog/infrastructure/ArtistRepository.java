package com.svara.catalog.infrastructure;

import com.svara.catalog.domain.ArtistEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArtistRepository extends JpaRepository<ArtistEntity, UUID> {
    Optional<ArtistEntity> findByUserId(UUID userId);
}
