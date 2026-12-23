package com.helmy.ecommerce.database;

import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
class ContainerMigrationTest extends MigrationScenarios {
    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4.13");

    String url() { return MYSQL.getJdbcUrl(); }
    String username() { return MYSQL.getUsername(); }
    String password() { return MYSQL.getPassword(); }
}
