package com.svara.identity.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.svara.common.config.CorsConfig;
import com.svara.common.config.SecurityConfig;
import com.svara.common.security.ApiAccessDeniedHandler;
import com.svara.common.security.ApiAuthenticationEntryPoint;
import com.svara.common.security.JwtAuthenticationFilter;
import com.svara.common.security.JwtService;
import com.svara.identity.application.AuthenticationService;
import com.svara.identity.application.IssuedSession;
import com.svara.identity.application.PasswordResetService;
import com.svara.identity.application.UserService;
import com.svara.identity.infrastructure.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AuthController.class, UserController.class})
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
class IdentitySecurityControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthenticationService authenticationService;
    @MockBean
    private PasswordResetService passwordResetService;
    @MockBean
    private UserService userService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private UserRepository userRepository;

    @Test
    void protectedProfileRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void registrationValidationReturnsStandardApiError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "listener",
                                  "email": "not-an-email",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void registrationSetsHttpOnlyRefreshCookieAndReturnsAccessToken() throws Exception {
        AuthResponse authResponse = new AuthResponse(
                "access-token",
                "Bearer",
                900,
                new UserProfileResponse(
                        java.util.UUID.randomUUID(),
                        "listener",
                        "listener@example.com",
                        null,
                        "USER",
                        null,
                        java.time.Instant.parse("2026-01-01T00:00:00Z"),
                        new ListeningPreferencesResponse(List.of(), List.of(), null, false)
                )
        );
        when(authenticationService.register(any(RegisterRequest.class)))
                .thenReturn(new IssuedSession(authResponse, "opaque-refresh-token"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "listener",
                                  "email": "listener@example.com",
                                  "password": "correct horse battery"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(header().string("Set-Cookie",
                        org.hamcrest.Matchers.allOf(
                                org.hamcrest.Matchers.containsString("svara_refresh=opaque-refresh-token"),
                                org.hamcrest.Matchers.containsString("HttpOnly"),
                                org.hamcrest.Matchers.containsString("SameSite=Strict")
                        )));
    }
}
