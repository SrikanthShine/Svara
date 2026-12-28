package com.svara.common.security;

import java.util.UUID;
import com.svara.identity.domain.UserRole;

public record AuthenticatedUser(UUID id, String email, UserRole role) {
}
