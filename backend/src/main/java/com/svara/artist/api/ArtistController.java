package com.svara.artist.api;

import com.svara.artist.application.ArtistSubmissionService;
import com.svara.catalog.api.ArtistSubmissionResponse;
import com.svara.catalog.api.ArtistProfileResponse;
import com.svara.common.api.ApiResponse;
import com.svara.common.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/artist")
public class ArtistController {
    private final ArtistSubmissionService submissionService;

    public ArtistController(ArtistSubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @GetMapping("/submissions")
    public ResponseEntity<ApiResponse<List<ArtistSubmissionResponse>>> getSubmissions(
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(ApiResponse.success(submissionService.getOwnSubmissions(user.id())));
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<ArtistProfileResponse>> getProfile(
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(ApiResponse.success(submissionService.getArtistProfile(user.id())));
    }

    @PostMapping("/songs")
    public ResponseEntity<ApiResponse<ArtistSubmissionResponse>> submitSong(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestPart("metadata") @Valid SubmitSongRequest metadata,
            @RequestPart("file") MultipartFile file
    ) {
        ArtistSubmissionResponse response = submissionService.submit(user.id(), metadata, file);
        return ResponseEntity.accepted().body(ApiResponse.success(response));
    }
}
