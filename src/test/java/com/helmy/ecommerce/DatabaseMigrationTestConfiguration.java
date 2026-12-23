package com.helmy.ecommerce;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
public class DatabaseMigrationTestConfiguration {
    @Bean
    FlywayMigrationStrategy testMigration() {
        return flyway -> {
            String url = System.getenv("ECOMMERCE_TEST_MYSQL_URL");
            if (url == null || !url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/ecommerce_phase1_test")) {
                throw new IllegalStateException("Dedicated test database required");
            }
            flyway.clean();
            flyway.migrate();
        };
    }
}
