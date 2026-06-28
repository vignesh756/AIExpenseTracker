package com.expensetracker.auth.util;

import org.springframework.http.ResponseCookie;

public final class CookieUtil {

    private CookieUtil() {}

    public static ResponseCookie buildRefreshCookie(String token, long maxAgeSeconds, boolean secure) {
        return ResponseCookie.from("refreshToken", token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAgeSeconds)
                .build();
    }

    public static ResponseCookie clearRefreshCookie(boolean secure) {
        return ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(0)
                .build();
    }
}
