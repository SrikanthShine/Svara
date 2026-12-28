package com.svara.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.svara.common.exception.ApiException;
import com.svara.common.security.JwtService;
import com.svara.common.security.TokenUtility;
import com.svara.identity.api.AuthResponse;
import com.svara.identity.api.ListeningPreferencesResponse;
import com.svara.identity.api.RegisterRequest;
import com.svara.identity.api.UserProfileResponse;
import com.svara.identity.domain.RefreshTokenEntity;
import com.svara.identity.domain.UserEntity;
import com.svara.identity.domain.UserRole;
import com.svara.identity.infrastructure.RefreshTokenRepository;
import com.svara.identity.infrastructure.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserProfileMapper userProfileMapper;

    private BCryptPasswordEncoder passwordEncoder;
    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authenticationService = new AuthenticationService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtService,
                new TokenUtility(),
                userProfileMapper,
                Clock.systemUTC(),
                Duration.ofDays(30)
        );
    }

    @Test
    void registrationNormalizesIdentityAndStoresOnlyPasswordHash() {
        when(userRepository.existsByUsername("listener")).thenReturn(false);
        when(userRepository.existsByEmail("listener@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userProfileMapper.toResponse(any(UserEntity.class))).thenAnswer(invocation -> profile(invocation.getArgument(0)));
        when(jwtService.createAccessToken(any(UUID.class))).thenReturn("access-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(900L);

        IssuedSession result = authenticationService.register(new RegisterRequest(
                " Listener ",
                " Listener@Example.com ",
                "correct horse battery",
                "Listener",
                List.of("Folk"),
                List.of("Hindi")
        ));

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).saveAndFlush(captor.capture());
        UserEntity storedUser = captor.getValue();
        assertEquals("listener", storedUser.getUsername());
        assertEquals("listener@example.com", storedUser.getEmail());
        assertEquals(UserRole.USER, storedUser.getRole());
        assertFalse(storedUser.getPasswordHash().equals("correct horse battery"));
        assertEquals(true, passwordEncoder.matches("correct horse battery", storedUser.getPasswordHash()));
        assertEquals(List.of("Folk"), storedUser.getListeningPreferences().getPreferredGenres());
        assertEquals("access-token", result.response().accessToken());
        assertFalse(result.refreshToken().isBlank());
        verify(refreshTokenRepository).save(any());
    }

    @Test
    void registrationRejectsExistingEmailBeforeWriting() {
        when(userRepository.existsByUsername("listener")).thenReturn(false);
        when(userRepository.existsByEmail("listener@example.com")).thenReturn(true);

        ApiException error = assertThrows(ApiException.class, () -> authenticationService.register(
                new RegisterRequest("listener", "listener@example.com", "correct horse battery", null, null, null)
        ));

        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void refreshRotatesTokenAndPersistsOnlyItsHash() {
        String oldToken = "old-refresh-token";
        TokenUtility tokenUtility = new TokenUtility();
        String oldTokenHash = tokenUtility.hash(oldToken);
        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                "listener",
                "listener@example.com",
                "password-hash",
                UserRole.USER,
                null
        );
        when(refreshTokenRepository.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                eq(oldTokenHash),
                any(Instant.class)
        )).thenReturn(Optional.of(new RefreshTokenEntity(
                UUID.randomUUID(),
                user,
                oldTokenHash,
                Instant.now().plus(Duration.ofDays(1))
        )));
        when(refreshTokenRepository.revokeIfActive(eq(oldTokenHash), any(Instant.class), any(String.class)))
                .thenReturn(1);
        when(userProfileMapper.toResponse(user)).thenReturn(profile(user));
        when(jwtService.createAccessToken(user.getId())).thenReturn("rotated-access-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(900L);

        IssuedSession result = authenticationService.refresh(oldToken);

        ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertNotEquals(oldToken, result.refreshToken());
        assertEquals(tokenUtility.hash(result.refreshToken()), captor.getValue().getTokenHash());
        assertFalse(captor.getValue().getTokenHash().equals(result.refreshToken()));
    }

    @Test
    void refreshRejectsPreviouslyRotatedToken() {
        String oldToken = "already-rotated-token";
        when(refreshTokenRepository.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                eq(new TokenUtility().hash(oldToken)),
                any(Instant.class)
        )).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class, () -> authenticationService.refresh(oldToken));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatus());
        assertEquals("INVALID_REFRESH_TOKEN", error.getCode());
        verify(refreshTokenRepository, never()).save(any());
    }

    private UserProfileResponse profile(UserEntity user) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole().name(),
                null,
                null,
                new ListeningPreferencesResponse(List.of(), List.of(), null, false)
        );
    }
}
