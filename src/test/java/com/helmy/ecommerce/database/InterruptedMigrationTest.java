package com.helmy.ecommerce.database;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.DriverManager;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@EnabledIfEnvironmentVariable(named = "EMPTY_INTERRUPTION_TEST_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/interrupted")
class InterruptedMigrationTest {
    @Test
    void committedSnapshotColumnsBlockReplayAndFlywayRefusesRetry() throws SQLException {
        String url = System.getenv("EMPTY_INTERRUPTION_TEST_URL");
        String user = System.getenv("ECOMMERCE_TEST_MYSQL_USERNAME");
        String password = System.getenv("ECOMMERCE_TEST_MYSQL_PASSWORD");
        try (var connection = DriverManager.getConnection(url, user, password);
             var statement = connection.createStatement()) {
            try (var tables = statement.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()")) {
                tables.next();
                assertThat(tables.getInt(1)).isZero();
            }
            Flyway.configure().dataSource(url, user, password).target("1").load().migrate();
            statement.execute("ALTER TABLE order_item ADD product_name VARCHAR(255), ADD product_currency VARCHAR(3)");
            Flyway flyway = Flyway.configure().dataSource(url, user, password).load();
            Throwable cause = assertThrows(FlywayException.class, flyway::migrate);
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            assertThat(cause).isInstanceOf(SQLException.class);
            assertThat(((SQLException) cause).getErrorCode()).isEqualTo(1060);
            assertThat(cause.getMessage()).contains("product_name");
            assertThrows(FlywayException.class, flyway::migrate);
            try (var rows = statement.executeQuery("SELECT version, success FROM flyway_schema_history ORDER BY installed_rank")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("1");
                assertThat(rows.getBoolean(2)).isTrue();
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("2");
                assertThat(rows.getBoolean(2)).isFalse();
                assertThat(rows.next()).isFalse();
            }
        }
    }
}
