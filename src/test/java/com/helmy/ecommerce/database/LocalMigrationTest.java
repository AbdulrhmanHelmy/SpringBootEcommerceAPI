package com.helmy.ecommerce.database;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "ECOMMERCE_TEST_MYSQL_URL", matches = "jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/ecommerce_phase1_test")
class LocalMigrationTest extends MigrationScenarios {
    String url() { return System.getenv("ECOMMERCE_TEST_MYSQL_URL"); }
    String username() { return System.getenv("ECOMMERCE_TEST_MYSQL_USERNAME"); }
    String password() { return System.getenv("ECOMMERCE_TEST_MYSQL_PASSWORD"); }
}
