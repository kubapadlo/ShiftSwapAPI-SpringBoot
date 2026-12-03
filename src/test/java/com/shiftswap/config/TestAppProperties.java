package com.shiftswap.config;

import java.time.LocalTime;

// Poprawna konfiguracja dla testów jednostkowych, zgodna z application-test.yml
public final class TestAppProperties {

    private TestAppProperties() {
    }

    public static AppProperties valid() {
        return new AppProperties(
                new AppProperties.Jwt("test-secret-that-is-at-least-32-bytes-long"),
                "http://localhost:3000",
                new AppProperties.Manager("manager@shiftswap.dev", "test-manager-password"),
                new AppProperties.OpeningHours(LocalTime.of(8, 0), LocalTime.of(22, 0)),
                new AppProperties.R2("https://test-account.r2.cloudflarestorage.com",
                        "test-access-key", "test-secret-key", "shiftswap-test"));
    }
}
