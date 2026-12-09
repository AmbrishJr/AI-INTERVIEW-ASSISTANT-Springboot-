package com.aicoach;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class AiCoachApplication {

    private static final Logger log = LoggerFactory.getLogger(AiCoachApplication.class);

    private final Environment environment;

    public AiCoachApplication(Environment environment) {
        this.environment = environment;
    }

    public static void main(String[] args) {
        SpringApplication.run(AiCoachApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logDatabaseMode() {
        String url = environment.getProperty("spring.datasource.url", "");
        if (url.startsWith("jdbc:h2:")) {
            log.warn("Using H2 in-memory database: users are kept in memory and lost on restart");
        }
    }
}
