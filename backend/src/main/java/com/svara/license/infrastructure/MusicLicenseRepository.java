package com.svara.license.infrastructure;

import com.svara.license.domain.MusicLicenseEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MusicLicenseRepository extends JpaRepository<MusicLicenseEntity, UUID> {
    @Modifying
    @Query("DELETE FROM MusicLicenseEntity license WHERE license.song.id = :songId")
    void deleteBySongId(@Param("songId") UUID songId);
}
