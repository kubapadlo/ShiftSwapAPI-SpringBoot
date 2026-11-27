package com.shiftswap.config;

import com.google.genai.Client;
import com.google.genai.types.ClientOptions;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class AiConfig {

    private final String apiKey;

    public AiConfig(@Value("${spring.ai.google.genai.api-key}") String apiKey) {
        this.apiKey = apiKey;
    }

    // ------llm-timeout------
    @Bean
    public Client googleGenAiClient() {
        OkHttpClient httpClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(5))
                .readTimeout(Duration.ofSeconds(30))
                .build();
        HttpOptions httpOptions = HttpOptions.builder()
                .retryOptions(HttpRetryOptions.builder().attempts(1).build())
                .build();
        return Client.builder()
                .apiKey(apiKey)
                .clientOptions(ClientOptions.builder().customHttpClient(httpClient).build())
                .httpOptions(httpOptions)
                .build();
    }
}
