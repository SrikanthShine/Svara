package com.svara.moderation.api;

import com.svara.common.api.ApiResponse;
import com.svara.moderation.application.AdminSongManagementService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/songs")
public class AdminSongController {
    private final AdminSongManagementService songManagementService;

    public AdminSongController(AdminSongManagementService songManagementService) {
        this.songManagementService = songManagementService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AdminSongResponse>>> getSongs() {
        return ResponseEntity.ok(ApiResponse.success(songManagementService.getSongs()));
    }

    @DeleteMapping("/{songId}")
    public ResponseEntity<Void> deleteSong(@PathVariable UUID songId) {
        songManagementService.deleteSong(songId);
        return ResponseEntity.noContent().build();
    }
}
