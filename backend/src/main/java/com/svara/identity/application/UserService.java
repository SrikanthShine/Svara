package com.svara.identity.application;

import com.svara.common.exception.ApiException;
import com.svara.identity.api.ChangePasswordRequest;
import com.svara.identity.api.ListeningPreferencesResponse;
import com.svara.identity.api.UpdateListeningPreferencesRequest;
import com.svara.identity.api.UpdateProfileRequest;
import com.svara.identity.api.UserProfileResponse;
import com.svara.identity.domain.ListeningPreferenceEntity;
import com.svara.identity.domain.UserEntity;
import com.svara.identity.infrastructure.RefreshTokenRepository;
import com.svara.identity.infrastructure.UserRepository;
import com.svara.upload.ProfileImageStorageService;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileMapper userProfileMapper;
    private final ProfileImageStorageService profileImageStorageService;
    private final Clock clock;

    public UserService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            UserProfileMapper userProfileMapper,
            ProfileImageStorageService profileImageStorageService,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.userProfileMapper = userProfileMapper;
        this.profileImageStorageService = profileImageStorageService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        return userProfileMapper.toResponse(findUser(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        UserEntity user = findUser(userId);
        if (request.displayName() != null) {
            user.setDisplayName(request.displayName().isBlank() ? null : request.displayName().trim());
        }
        return userProfileMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public ListeningPreferencesResponse updatePreferences(
            UUID userId,
            UpdateListeningPreferencesRequest request
    ) {
        UserEntity user = findUser(userId);
        ListeningPreferenceEntity preferences = user.getListeningPreferences();
        preferences.update(
                request.preferredGenres(),
                request.preferredLanguages(),
                request.dailyListeningLimitSeconds(),
                request.remindersEnabled()
        );
        return toPreferencesResponse(preferences);
    }

    @Transactional
    public UserProfileResponse changePassword(UUID userId, ChangePasswordRequest request) {
        UserEntity user = findUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CURRENT_PASSWORD_INVALID", "Current password is incorrect");
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Password must not exceed 72 UTF-8 bytes");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokenRepository.revokeAllForUser(userId, clock.instant());
        return userProfileMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserProfileResponse uploadProfileImage(UUID userId, MultipartFile file) {
        UserEntity user = findUser(userId);
        String storageKey = profileImageStorageService.store(userId, file);
        user.setProfileImageKey(storageKey);
        return userProfileMapper.toResponse(userRepository.save(user));
    }

    private UserEntity findUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found"));
    }

    private ListeningPreferencesResponse toPreferencesResponse(ListeningPreferenceEntity preferences) {
        return new ListeningPreferencesResponse(
                preferences.getPreferredGenres(),
                preferences.getPreferredLanguages(),
                preferences.getDailyListeningLimitSeconds(),
                preferences.isRemindersEnabled()
        );
    }
}
