package com.svara.catalog.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.svara.artist.api.ArtistController;
import com.svara.artist.application.ArtistSubmissionService;
import com.svara.catalog.application.CatalogService;
import com.svara.catalog.api.CatalogController;
import com.svara.catalog.api.SongPageResponse;
import com.svara.common.config.CorsConfig;
import com.svara.common.config.SecurityConfig;
import com.svara.common.security.ApiAccessDeniedHandler;
import com.svara.common.security.ApiAuthenticationEntryPoint;
import com.svara.common.security.JwtAuthenticationFilter;
import com.svara.common.security.JwtService;
import com.svara.identity.infrastructure.UserRepository;
import com.svara.moderation.api.AdminModerationController;
import com.svara.moderation.api.AdminSongController;
import com.svara.moderation.application.AdminModerationService;
import com.svara.moderation.application.AdminSongManagementService;
import com.svara.streaming.api.StreamingController;
import com.svara.streaming.application.StreamingService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        CatalogController.class,
        ArtistController.class,
        AdminModerationController.class,
        AdminSongController.class,
        StreamingController.class
})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        JwtAuthenticationFilter.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.jwt.issuer=svara-tests",
        "app.jwt.access-token-ttl=PT15M",
        "app.auth.refresh-token-ttl=P30D",
        "app.auth.refresh-cookie-name=svara_refresh",
        "app.auth.cookie-secure=false"
})
class MusicAccessControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CatalogService catalogService;
    @MockBean
    private ArtistSubmissionService artistSubmissionService;
    @MockBean
    private AdminModerationService adminModerationService;
    @MockBean
    private AdminSongManagementService adminSongManagementService;
    @MockBean
    private StreamingService streamingService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private UserRepository userRepository;

    @Test
    void catalogIsPublic() throws Exception {
        when(catalogService.getSongs(isNull(), eq(0), eq(20)))
                .thenReturn(new SongPageResponse(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/songs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray());
    }

    @Test
    void artistSubmissionsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/artist/submissions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void regularUsersCannotSubmitArtistSongs() throws Exception {
        mockMvc.perform(post("/api/v1/artist/songs"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void regularUsersCannotModerateSongs() throws Exception {
        mockMvc.perform(get("/api/v1/admin/submissions"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void regularUsersCannotDeleteSongs() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/admin/songs/{songId}", java.util.UUID.randomUUID()))
                .andExpect(status().isForbidden());
    }
}
