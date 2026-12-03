package com.shiftswap.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

// ------fail-fast-config------
class AppPropertiesTest {

    private static final String[] VALID = {
            "app.jwt.secret=test-secret-that-is-at-least-32-bytes-long",
            "app.cors-allowed-origin=http://localhost:3000",
            "app.manager.email=manager@shiftswap.dev",
            "app.manager.password=secret",
            "app.opening-hours.opens-at=08:00",
            "app.opening-hours.closes-at=22:00",
            "app.r2.endpoint=https://test-account.r2.cloudflarestorage.com",
            "app.r2.access-key-id=key",
            "app.r2.secret-access-key=secret",
            "app.r2.bucket=bucket"
    };

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfig.class);

    @Test
    void validConfigurationStarts() {
        runner.withPropertyValues(VALID).run(context -> {
            assertThat(context).hasNotFailed();
            AppProperties properties = context.getBean(AppProperties.class);
            assertThat(properties.jwt().secret()).isEqualTo("test-secret-that-is-at-least-32-bytes-long");
            assertThat(properties.openingHours().opensAt()).isEqualTo(LocalTime.of(8, 0));
        });
    }

    @Test
    void emptyValuesStopStartupAndAreAllReportedAtOnce() {
        runner.withPropertyValues(VALID)
                .withPropertyValues(
                        "app.jwt.secret=",
                        "app.manager.password=",
                        "app.r2.bucket=")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(BindValidationException.class)
                            .hasMessageContainingAll("jwt.secret", "manager.password", "r2.bucket");
                });
    }

    // Ładuje prawdziwy application.yml bez zmiennych środowiskowych: każda nieustawiona
    // zmienna musi zatrzymać start, a nie przejść jako tekst "${VAR}"
    @Test
    void unsetEnvironmentVariablesStopStartupAndAreAllReportedAtOnce() {
        new ApplicationContextRunner()
                .withInitializer(context -> {
                    MutablePropertySources sources = context.getEnvironment().getPropertySources();
                    sources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
                    sources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
                })
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(PropertiesConfig.class)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(BindValidationException.class)
                            .hasMessageContainingAll(
                                    "jwt.secret", "corsAllowedOrigin", "manager.email", "manager.password",
                                    "r2.endpoint", "r2.accessKeyId", "r2.secretAccessKey", "r2.bucket");
                });
    }

    @Test
    void missingGroupStopsStartup() {
        runner.withPropertyValues("app.cors-allowed-origin=http://localhost:3000").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .rootCause()
                    .isInstanceOf(BindValidationException.class)
                    .hasMessageContainingAll("jwt", "manager", "openingHours", "r2");
        });
    }

    @Test
    void tooShortJwtSecretStopsStartup() {
        runner.withPropertyValues(VALID)
                .withPropertyValues("app.jwt.secret=too-short")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining("must be at least 32 characters");
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(AppProperties.class)
    static class PropertiesConfig {
    }
}
