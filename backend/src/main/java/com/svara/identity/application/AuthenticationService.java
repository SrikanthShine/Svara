package com.svara.identity.application;

import com.svara.common.exception.ApiException;
import com.svara.common.security.JwtService;
import com.svara.common.security.TokenUtility;
import com.svara.identity.api.AuthResponse;
import com.svara.identity.api.ListeningPreferencesResponse;
import com.svara.identity.api.LoginRequest;
import com.svara.identity.api.RegisterRequest;
import com.svara.identity.api.UserProfileResponse;
import com.svara.identity.domain.AccountStatus;
import com.svara.identity.domain.ListeningPreferenceEntity;
import com.svara.identity.domain.RefreshTokenEntity;
import com.svara.identity.domain.UserEntity;
import com.svara.identity.domain.UserRole;
import com.svara.identity.infrastructure.RefreshTokenRepository;
import com.svara.identity.infrastructure.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private static final String DUMMY_PASSWORD_HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenUtility tokenUtility;
    private final UserProfileMapper userProfileMapper;
    private final Clock clock;
    private final Duration refreshTokenTtl;

    public AuthenticationService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenUtility tokenUtility,
            UserProfileMapper userProfileMapper,
            Clock clock,
            @Value("${app.auth.refresh-token-ttl}") Duration refreshTokenTtl
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenUtility = tokenUtility;
        this.userProfileMapper = userProfileMapper;
        this.clock = clock;
        this.refreshTokenTtl = refreshTokenTtl;
        if (refreshTokenTtl.isNegative() || refreshTokenTtl.isZero()) {
            throw new IllegalArgumentException("Refresh-token TTL must be positive");
        }
    }

    @Transactional
    public IssuedSession register(RegisterRequest request) {
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsername(username) || userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_CONFLICT", "Username or email is already in use");
        }
        validatePasswordByteLength(request.password());

        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                username,
                email,
                passwordEncoder.encode(request.password()),
                UserRole.USER,
                normalizeDisplayName(request.displayName())
        );
        ListeningPreferenceEntity preferences = new ListeningPreferenceEntity(UUID.randomUUID(), user);
        preferences.update(
                request.preferredGenres() == null ? List.of() : request.preferredGenres(),
                request.preferredLanguages() == null ? List.of() : request.preferredLanguages(),
                null,
                false
        );
        user.setListeningPreferences(preferences);
        userRepository.saveAndFlush(user);
        return issueSession(user);
    }

    @Transactional
    public IssuedSession login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        UserEntity user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.password(), DUMMY_PASSWORD_HASH);
            throw invalidCredentials();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "This account is disabled");
        }
        return issueSession(user);
    }

    @Transactional
    public IssuedSession refresh(String rawRefreshToken) {
        Instant now = clock.instant();
        String currentHash = tokenUtility.hash(rawRefreshToken);
        RefreshTokenEntity current = refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(currentHash, now)
                .orElseThrow(this::invalidRefreshToken);
        if (current.getUser().getStatus() != AccountStatus.ACTIVE) {
            refreshTokenRepository.revokeByHash(currentHash, now);
            throw invalidRefreshToken();
        }

        String replacement = tokenUtility.createOpaqueToken();
        String replacementHash = tokenUtility.hash(replacement);
        if (refreshTokenRepository.revokeIfActive(currentHash, now, replacementHash) != 1) {
            throw invalidRefreshToken();
        }
        refreshTokenRepository.save(new RefreshTokenEntity(
                UUID.randomUUID(),
                current.getUser(),
                replacementHash,
                now.plus(refreshTokenTtl)
        ));
        return new IssuedSession(createResponse(current.getUser()), replacement);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.revokeByHash(tokenUtility.hash(rawRefreshToken), clock.instant());
        }
    }

    @Transactional
    public void revokeAllRefreshTokens(UUID userId) {
        refreshTokenRepository.revokeAllForUser(userId, clock.instant());
    }

    private IssuedSession issueSession(UserEntity user) {
        String refreshToken = tokenUtility.createOpaqueToken();
        refreshTokenRepository.save(new RefreshTokenEntity(
                UUID.randomUUID(),
                user,
                tokenUtility.hash(refreshToken),
                clock.instant().plus(refreshTokenTtl)
        ));
        return new IssuedSession(createResponse(user), refreshToken);
    }

    private AuthResponse createResponse(UserEntity user) {
        UserProfileResponse profile = userProfileMapper.toResponse(user);
        return new AuthResponse(jwtService.createAccessToken(user.getId()), "Bearer",
                jwtService.getAccessTokenTtlSeconds(), profile);
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email or password is incorrect");
    }

    private ApiException invalidRefreshToken() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired");
    }

    private void validatePasswordByteLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Password must not exceed 72 UTF-8 bytes");
        }
    }

    private String normalizeDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        return displayName.trim();
    }
}
