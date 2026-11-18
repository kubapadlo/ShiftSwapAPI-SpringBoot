package com.shiftswap.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// ------openapi------
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI shiftSwapOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ShiftSwap API")
                        .description("Shift exchange for restaurant employees")
                        .version("0.0.1"));
    }
}
