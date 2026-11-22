package com.shiftswap.security;

import com.shiftswap.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

// ------http-only-cookie------
@Component
public class CookieUtil {

    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";

    private final boolean secure;

    public CookieUtil(@Value("${app.cookie-secure}") boolean secure) {
        this.secure = secure;
    }

    public String accessTokenCookie(String token) {
        return buildCookie(ACCESS_TOKEN_COOKIE, token, "/", JwtService.ACCESS_TOKEN_TTL);
    }

    public String refreshTokenCookie(String token) {
        return buildCookie(REFRESH_TOKEN_COOKIE, token, "/api/auth", AuthService.REFRESH_TOKEN_TTL);
    }

    public String clearAccessTokenCookie() {
        return buildCookie(ACCESS_TOKEN_COOKIE, "", "/", Duration.ZERO);
    }

    public String clearRefreshTokenCookie() {
        return buildCookie(REFRESH_TOKEN_COOKIE, "", "/api/auth", Duration.ZERO);
    }

    private String buildCookie(String name, String value, String path, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(path)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
