package com.svara.license.infrastructure;

import com.svara.license.domain.MusicLicenseEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MusicLicenseRepository extends JpaRepository<MusicLicenseEntity, UUID> {
}
