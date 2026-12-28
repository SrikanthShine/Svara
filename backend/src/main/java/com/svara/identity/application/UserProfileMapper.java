package com.svara.identity.application;

import com.svara.identity.api.ListeningPreferencesResponse;
import com.svara.identity.api.UserProfileResponse;
import com.svara.identity.domain.ListeningPreferenceEntity;
import com.svara.identity.domain.UserEntity;
import com.svara.upload.ProfileImageStorageService;
import org.springframework.stereotype.Component;

@Component
public class UserProfileMapper {
    private final ProfileImageStorageService profileImageStorageService;

    public UserProfileMapper(ProfileImageStorageService profileImageStorageService) {
        this.profileImageStorageService = profileImageStorageService;
    }

    public UserProfileResponse toResponse(UserEntity user) {
        ListeningPreferenceEntity preferences = user.getListeningPreferences();
        ListeningPreferencesResponse preferenceResponse = new ListeningPreferencesResponse(
                preferences.getPreferredGenres(),
                preferences.getPreferredLanguages(),
                preferences.getDailyListeningLimitSeconds(),
                preferences.isRemindersEnabled()
        );
        String profileImageUrl = user.getProfileImageKey() == null
                ? null
                : profileImageStorageService.publicUrl(user.getProfileImageKey());
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole().name(),
                profileImageUrl,
                user.getCreatedAt(),
                preferenceResponse
        );
    }
}
