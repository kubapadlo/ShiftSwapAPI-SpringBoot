// Konfiguracja aplikacji (app.*) walidowana przy starcie: brakująca lub pusta wartość
// zatrzymuje start z listą wszystkich błędów naraz (fail fast).

package com.shiftswap.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.LocalTime;

@Validated
@ConfigurationProperties("app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @NotBlank String corsAllowedOrigin,
        @Valid @NotNull Manager manager,
        @Valid @NotNull OpeningHours openingHours,
        @Valid @NotNull R2 r2) {
    
    public record Jwt(@NotBlank @Size(min = 32, message = "must be at least 32 characters") String secret) {
    }

    public record Manager(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record OpeningHours(@NotNull LocalTime opensAt, @NotNull LocalTime closesAt) {
    }

    public record R2(@NotBlank String endpoint,
                     @NotBlank String accessKeyId,
                     @NotBlank String secretAccessKey,
                     @NotBlank String bucket) {
    }
}
