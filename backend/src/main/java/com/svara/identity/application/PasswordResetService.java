package com.svara.identity.application;

import com.svara.common.exception.ApiException;
import com.svara.common.security.TokenUtility;
import com.svara.identity.domain.AccountStatus;
import com.svara.identity.domain.PasswordResetTokenEntity;
import com.svara.identity.infrastructure.PasswordResetTokenRepository;
import com.svara.identity.infrastructure.RefreshTokenRepository;
import com.svara.identity.infrastructure.UserRepository;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PasswordResetService {
    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenUtility tokenUtility;
    private final Clock clock;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean mailEnabled;
    private final String mailFrom;
    private final String frontendBaseUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenUtility tokenUtility,
            Clock clock,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.enabled}") boolean mailEnabled,
            @Value("${app.mail.from}") String mailFrom,
            @Value("${app.mail.frontend-base-url}") String frontendBaseUrl
    ) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenUtility = tokenUtility;
        this.clock = clock;
        this.mailSenderProvider = mailSenderProvider;
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @Transactional
    public void requestReset(String email) {
        JavaMailSender mailSender = configuredMailSender();
        userRepository.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))
                .filter(user -> user.getStatus() == AccountStatus.ACTIVE)
                .ifPresent(user -> {
                    String rawToken = tokenUtility.createOpaqueToken();
                    passwordResetTokenRepository.save(new PasswordResetTokenEntity(
                            UUID.randomUUID(),
                            user,
                            tokenUtility.hash(rawToken),
                            clock.instant().plus(Duration.ofMinutes(30))
                    ));
                    sendResetEmail(mailSender, user.getEmail(), rawToken);
                });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Password must not exceed 72 UTF-8 bytes");
        }
        Instant now = clock.instant();
        PasswordResetTokenEntity resetToken = passwordResetTokenRepository
                .findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(tokenUtility.hash(rawToken), now)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_RESET_TOKEN",
                        "Password reset token is invalid or expired"
                ));
        var user = resetToken.getUser();
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN", "Password reset token is invalid or expired");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        resetToken.markUsed(now);
        refreshTokenRepository.revokeAllForUser(user.getId(), now);
    }

    private JavaMailSender configuredMailSender() {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (!mailEnabled || mailSender == null || !StringUtils.hasText(mailFrom)) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PASSWORD_RESET_UNAVAILABLE",
                    "Password reset email is not configured"
            );
        }
        return mailSender;
    }

    private void sendResetEmail(JavaMailSender mailSender, String email, String rawToken) {
        String resetUrl = frontendBaseUrl.replaceAll("/+$", "")
                + "/reset-password?token="
                + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("Reset your Svara password");
        message.setText("Use this one-time link within 30 minutes to reset your Svara password:\n\n" + resetUrl);
        mailSender.send(message);
    }
}
