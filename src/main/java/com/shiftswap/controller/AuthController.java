package com.shiftswap.controller;

import com.shiftswap.dto.AuthTokens;
import com.shiftswap.dto.LoginRequest;
import com.shiftswap.dto.RegisterRequest;
import com.shiftswap.dto.UserResponse;
import com.shiftswap.security.CookieUtil;
import com.shiftswap.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth")
public class AuthController {

    private final AuthService authService;
    private final CookieUtil cookieUtil;

    public AuthController(AuthService authService, CookieUtil cookieUtil) {
        this.authService = authService;
        this.cookieUtil = cookieUtil;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new employee account")
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Log in and receive tokens in HttpOnly cookies")
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest request) {
        AuthTokens tokens = authService.login(request);
        return responseWithCookies(tokens);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Get a new pair of tokens using the refresh token cookie")
    public ResponseEntity<Void> refresh(
            @CookieValue(name = CookieUtil.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        AuthTokens tokens = authService.refresh(refreshToken);
        return responseWithCookies(tokens);
    }

    @PostMapping("/logout")
    @Operation(summary = "Log out and clear token cookies")
    public ResponseEntity<Void> logout(
            @CookieValue(name = CookieUtil.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieUtil.clearAccessTokenCookie())
                .header(HttpHeaders.SET_COOKIE, cookieUtil.clearRefreshTokenCookie())
                .build();
    }

    private ResponseEntity<Void> responseWithCookies(AuthTokens tokens) {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieUtil.accessTokenCookie(tokens.accessToken()))
                .header(HttpHeaders.SET_COOKIE, cookieUtil.refreshTokenCookie(tokens.refreshToken()))
                .build();
    }
}
