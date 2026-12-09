package com.aicoach.config;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Translates Node-style environment variables (DATABASE_URL, TRUST_PROXY) into Spring Boot properties
 * so the app can run with the exact same environment variables as the Express backend.
 */
public class EnvironmentVariablePostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> overrides = new HashMap<>();

        String trustProxy = environment.getProperty("TRUST_PROXY");
        if ("1".equals(trustProxy)) {
            overrides.put("server.forward-headers-strategy", "native");
        }

        String databaseUrl = environment.getProperty("DATABASE_URL");
        if (databaseUrl != null && !databaseUrl.isBlank()
                && !environment.containsProperty("SPRING_DATASOURCE_URL")) {
            applyDatabaseUrl(databaseUrl.trim(), overrides);
        }

        if (!overrides.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("aicoachEnvOverrides", overrides));
        }
    }

    private void applyDatabaseUrl(String databaseUrl, Map<String, Object> overrides) {
        if (databaseUrl.startsWith("jdbc:")) {
            overrides.put("spring.datasource.url", databaseUrl);
            return;
        }
        if (databaseUrl.startsWith("postgres://") || databaseUrl.startsWith("postgresql://")) {
            URI uri = URI.create(databaseUrl);
            String host = uri.getHost();
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            String path = uri.getPath();
            String query = uri.getRawQuery();
            String jdbcUrl = "jdbc:postgresql://" + host + ":" + port + path
                    + (query != null && !query.isBlank() ? "?" + query : "");
            overrides.put("spring.datasource.url", jdbcUrl);
            overrides.put("spring.datasource.driver-class-name", "org.postgresql.Driver");

            String userInfo = uri.getUserInfo();
            if (userInfo != null && !userInfo.isBlank()) {
                int colonIndex = userInfo.indexOf(':');
                if (colonIndex >= 0) {
                    overrides.put("spring.datasource.username", userInfo.substring(0, colonIndex));
                    overrides.put("spring.datasource.password", userInfo.substring(colonIndex + 1));
                } else {
                    overrides.put("spring.datasource.username", userInfo);
                }
            }
        }
    }
}
