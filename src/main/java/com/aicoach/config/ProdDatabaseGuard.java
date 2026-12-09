package com.aicoach.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.lang.NonNull;

/**
 * The prod profile must talk to PostgreSQL. Without this check, H2 on the classpath lets Spring
 * Boot fall back to an in-memory database, which then fails later with an unrelated Flyway/driver
 * error (or, worse, silently runs against H2).
 *
 * <p>Implemented as a {@link BeanFactoryPostProcessor} so it fails fast before Flyway or JPA start.
 */
@Configuration
@Profile("prod")
public class ProdDatabaseGuard implements BeanFactoryPostProcessor, EnvironmentAware {

    private Environment environment;

    @Override
    public void setEnvironment(@NonNull Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(@NonNull ConfigurableListableBeanFactory beanFactory) throws BeansException {
        String datasourceUrl = environment.getProperty("spring.datasource.url", "");
        if (!datasourceUrl.startsWith("jdbc:postgresql:")) {
            throw new IllegalStateException(
                    "The prod profile requires PostgreSQL. Set DATABASE_URL (postgresql://...) "
                            + "or SPRING_DATASOURCE_URL (jdbc:postgresql://...).");
        }
    }
}
