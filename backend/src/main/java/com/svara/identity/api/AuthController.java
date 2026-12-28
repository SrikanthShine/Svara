package com.svara.identity.api;

import com.svara.common.api.ApiResponse;
import com.svara.identity.application.AuthenticationService;
import com.svara.identity.application.IssuedSession;
import com.svara.identity.application.PasswordResetService;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthenticationService authenticationService;
    private final PasswordResetService passwordResetService;
    private final String refreshCookieName;
    private final Duration refreshTokenTtl;
    private final boolean secureCookie;

    public AuthController(
            AuthenticationService authenticationService,
            PasswordResetService passwordResetService,
            @Value("${app.auth.refresh-cookie-name}") String refreshCookieName,
            @Value("${app.auth.refresh-token-ttl}") Duration refreshTokenTtl,
            @Value("${app.auth.cookie-secure}") boolean secureCookie
    ) {
        this.authenticationService = authenticationService;
        this.passwordResetService = passwordResetService;
        this.refreshCookieName = refreshCookieName;
        this.refreshTokenTtl = refreshTokenTtl;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        IssuedSession session = authenticationService.register(request);
        return sessionResponse(session, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return sessionResponse(authenticationService.login(request), HttpStatus.OK);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @CookieValue(name = "${app.auth.refresh-cookie-name}", required = false) String refreshToken
    ) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new com.svara.common.exception.ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_REFRESH_TOKEN",
                    "Refresh token is invalid or expired"
            );
        }
        return sessionResponse(authenticationService.refresh(refreshToken), HttpStatus.OK);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<ApiMessage>> logout(
            @CookieValue(name = "${app.auth.refresh-cookie-name}", required = false) String refreshToken
    ) {
        authenticationService.logout(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .body(ApiResponse.success(new ApiMessage("Signed out")));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<ApiMessage>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        passwordResetService.requestReset(request.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success(new ApiMessage(
                        "If an active account matches that email, reset instructions will be sent."
                )));
    }

    @PostMapping("/reset-password")
    public ApiResponse<ApiMessage> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.token(), request.newPassword());
        return ApiResponse.success(new ApiMessage("Password has been reset. Sign in with the new password."));
    }

    private ResponseEntity<ApiResponse<AuthResponse>> sessionResponse(
            IssuedSession session,
            HttpStatus status
    ) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken()).toString())
                .body(ApiResponse.success(session.response()));
    }

    private ResponseCookie refreshCookie(String value) {
        return ResponseCookie.from(refreshCookieName, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(refreshTokenTtl)
                .build();
    }

    private ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from(refreshCookieName, "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}
