package com.portfolio.baggage.recovery.config;

import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Starts every demo with empty case tables, matching the freshly seeded tracking-service.
 * Only in the "demo" profile: wipe the schema, then run the migrations again.
 */
@Configuration
@Profile("demo")
public class DemoDataConfig {

    @Bean
    FlywayMigrationStrategy cleanThenMigrate() {
        return flyway -> {
            flyway.clean();
            flyway.migrate();
        };
    }
}
