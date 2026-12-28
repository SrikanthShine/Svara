package com.svara.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.JwtException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    @Test
    void createsAndParsesAccessTokenForUser() {
        JwtService jwtService = new JwtService(SECRET, "svara-tests", Duration.ofMinutes(15), Clock.systemUTC());
        UUID userId = UUID.randomUUID();

        assertEquals(userId, jwtService.parseUserId(jwtService.createAccessToken(userId)));
    }

    @Test
    void rejectsExpiredAccessToken() {
        JwtService jwtService = new JwtService(
                SECRET,
                "svara-tests",
                Duration.ofMinutes(15),
                Clock.fixed(Instant.parse("2020-01-01T00:00:00Z"), ZoneOffset.UTC)
        );
        String expiredToken = jwtService.createAccessToken(UUID.randomUUID());

        assertThrows(JwtException.class, () -> jwtService.parseUserId(expiredToken));
    }
}
