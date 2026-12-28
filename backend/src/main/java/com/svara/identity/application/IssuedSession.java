package com.svara.identity.application;

import com.svara.identity.api.AuthResponse;

public record IssuedSession(AuthResponse response, String refreshToken) {
}
