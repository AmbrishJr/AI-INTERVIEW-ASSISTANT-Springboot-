package com.aicoach.config;

import com.aicoach.exception.AiNotConfiguredException;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class AiConfig {

    @Bean
    public AiAvailability aiAvailability(@Value("${app.ai.api-key:}") String apiKey) {
        return new AiAvailability(apiKey);
    }

    @Bean
    public RestClient groqRestClient(
            @Value("${app.ai.base-url:https://api.groq.com/openai}") String baseUrl,
            @Value("${app.ai.timeout-seconds:20}") int timeoutSeconds) {
        Duration timeout = Duration.ofSeconds(timeoutSeconds);
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public static final class AiAvailability {
        private final String apiKey;

        public AiAvailability(String apiKey) {
            this.apiKey = apiKey == null ? "" : apiKey.trim();
        }

        public boolean isConfigured() {
            return !apiKey.isEmpty();
        }

        public void requireConfigured() {
            if (!isConfigured()) {
                throw new AiNotConfiguredException();
            }
        }

        public String apiKey() {
            return apiKey;
        }
    }
}
