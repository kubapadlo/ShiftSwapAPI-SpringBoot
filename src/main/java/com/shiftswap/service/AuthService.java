package com.shiftswap.service;

import com.shiftswap.dto.AuthTokens;
import com.shiftswap.dto.LoginRequest;
import com.shiftswap.dto.RegisterRequest;
import com.shiftswap.dto.UserResponse;
import com.shiftswap.entity.RefreshToken;
import com.shiftswap.entity.Role;
import com.shiftswap.entity.User;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.repository.RefreshTokenRepository;
import com.shiftswap.repository.UserRepository;
import com.shiftswap.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private static final long REFRESH_TOKEN_DAYS = 7;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException("Email is already registered");
        }
        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setName(request.name());
        user.setRole(Role.EMPLOYEE);
        userRepository.save(user);
        return toResponse(user);
    }

    @Transactional
    public AuthTokens login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        return createTokens(user);
    }

    // ------refresh-token------
    @Transactional
    public AuthTokens refresh(String token) {
        if (token == null) {
            throw new BadCredentialsException("Missing refresh token");
        }
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadCredentialsException("Refresh token expired");
        }
        refreshTokenRepository.delete(refreshToken);
        return createTokens(refreshToken.getUser());
    }

    @Transactional
    public void logout(String token) {
        if (token != null) {
            refreshTokenRepository.findByToken(token).ifPresent(refreshTokenRepository::delete);
        }
    }

    private AuthTokens createTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getEmail(), user.getRole());

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setExpiresAt(LocalDateTime.now().plusDays(REFRESH_TOKEN_DAYS));
        refreshTokenRepository.save(refreshToken);

        return new AuthTokens(accessToken, refreshToken.getToken());
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
