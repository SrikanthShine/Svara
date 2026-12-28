package com.svara.moderation.api;

import com.svara.catalog.api.ArtistSubmissionResponse;
import com.svara.common.api.ApiResponse;
import com.svara.common.security.AuthenticatedUser;
import com.svara.moderation.application.AdminModerationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/submissions")
public class AdminModerationController {
    private final AdminModerationService moderationService;

    public AdminModerationController(AdminModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ArtistSubmissionResponse>>> getPendingSubmissions() {
        return ResponseEntity.ok(ApiResponse.success(moderationService.getPendingSubmissions()));
    }

    @PatchMapping("/{submissionId}/approve")
    public ResponseEntity<ApiResponse<ArtistSubmissionResponse>> approve(
            @PathVariable UUID submissionId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(ApiResponse.success(moderationService.approve(submissionId, user.id())));
    }

    @PatchMapping("/{submissionId}/reject")
    public ResponseEntity<ApiResponse<ArtistSubmissionResponse>> reject(
            @PathVariable UUID submissionId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ReviewSubmissionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                moderationService.reject(submissionId, user.id(), request.remarks())
        ));
    }
}
