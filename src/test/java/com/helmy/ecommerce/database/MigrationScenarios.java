package com.helmy.ecommerce.database;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;

import java.sql.DriverManager;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

abstract class MigrationScenarios {
    abstract String url();
    abstract String username();
    abstract String password();

    @Test
    void cleanSchemaEnforcesConstraintsAndCanBeMigratedAgain() throws SQLException {
        Flyway flyway = flyway();
        flyway.clean();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(4);
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        execute("INSERT INTO category(id,name,created_at,updated_at) VALUES (1,'Books',NOW(),NOW())");
        assertThrows(SQLException.class, () -> execute("INSERT INTO product(name,stock,price,currency,is_available,category_id,created_at,updated_at,sku,slug) VALUES ('Book',-1,10,'EGP',1,1,NOW(),NOW(),'SKU-1','book')"));
        assertThrows(SQLException.class, () -> execute("INSERT INTO product(name,stock,price,currency,is_available,category_id,created_at,updated_at,sku,slug) VALUES ('Book',1,10,'EGP',1,99,NOW(),NOW(),'SKU-1','book')"));
        assertThat(scalar("SELECT column_type FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='product' AND column_name='price'")).isEqualTo("decimal(19,2)");
        assertThat(scalar("EXPLAIN FORMAT=JSON SELECT id FROM product FORCE INDEX(ix_v2_product_category_id) WHERE category_id=1 ORDER BY id")).contains("ix_v2_product_category_id");
    }

    @Test
    void baselinedLegacyRowsRetainIdsAndRawCredentialsAreRemoved() throws SQLException {
        legacy();
        execute("INSERT INTO user(id,email,username,password,role,balance,is_active,is_verified) VALUES (11,'fixture@example.test','Fixture','hash',1,12.345,1,1),(12,'other@example.test','Other','hash',0,0,1,1)");
        execute("INSERT INTO category(id,name) VALUES (21,'Books')");
        execute("INSERT INTO product(id,name,stock,price,currency,is_available,category_id) VALUES (31,'Book',5,2.345,'EGP',1,21)");
        execute("INSERT INTO fav_list(id,user_id) VALUES(41,11),(42,12)");
        execute("INSERT INTO fav_list_products VALUES(41,31)");
        execute("INSERT INTO orders(id,user_id,total_amount,order_status) VALUES(51,11,4.69,0)");
        execute("INSERT INTO order_item(id,order_id,product_id,price,quantity) VALUES(61,51,31,2.345,2)");
        execute("INSERT INTO payment(id,user_id,order_id,amount,date,method,status) VALUES(91,11,51,4.69,NOW(),'TEST','REFUNDED')");
        execute("INSERT INTO session(id,user_id,token,start_time,end_time) VALUES(71,11,'legacy-secret',NOW(),DATE_ADD(NOW(),INTERVAL 1 DAY))");
        execute("INSERT INTO email_verification_token(id,user_id,token,expiry_date) VALUES(81,11,'old-secret',DATE_ADD(NOW(),INTERVAL 1 DAY))");
        execute("DROP TABLE flyway_schema_history");
        Flyway flyway = flyway();
        flyway.baseline();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(3);
        assertThat(scalar("SELECT balance FROM user WHERE id=11")).isEqualTo("12.35");
        assertThat(scalar("SELECT role FROM user WHERE id=11")).isEqualTo("USER");
        assertThat(scalar("SELECT product_name FROM order_item WHERE id=61")).isEqualTo("Book");
        assertThat(scalar("SELECT order_status FROM orders WHERE id=51")).isEqualTo("NEW");
        assertThat(scalar("SELECT COUNT(*) FROM payment WHERE id=91 AND amount=4.69 AND settled_at=date AND refunded_at IS NOT NULL")).isEqualTo("1");
        assertThat(scalar("SELECT COUNT(*) FROM session WHERE id=71 AND revoked_at IS NOT NULL AND refresh_token_hash IS NULL")).isEqualTo("1");
        assertThat(scalar("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name IN ('session','email_verification_token') AND column_name='token'")).isEqualTo("0");
        execute("INSERT INTO fav_list_products VALUES(42,31)");
        assertThrows(SQLException.class, () -> execute("INSERT INTO fav_list_products VALUES(42,31)"));
    }

    @Test
    void invalidLegacyDataFailsBeforeSchemaChanges() throws SQLException {
        legacy();
        execute("INSERT INTO category(id,name) VALUES(1,'Books')");
        execute("INSERT INTO product(id,name,stock,price,currency,is_available,category_id) VALUES(1,'Book',-1,10,'EGP',1,1)");
        assertThrows(FlywayException.class, () -> flyway().migrate());
        assertThat(scalar("SELECT stock FROM product WHERE id=1")).isEqualTo("-1");
        assertThat(scalar("SELECT column_type FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='product' AND column_name='price'")).isEqualTo("double");
    }

    @Test
    void phaseTwoHashedCredentialsSurviveUpgrade() throws SQLException {
        legacy();
        execute("ALTER TABLE session DROP COLUMN token, ADD refresh_token_hash VARCHAR(64) UNIQUE, ADD family_id VARCHAR(255), ADD revoked_at DATETIME(6)");
        execute("ALTER TABLE email_verification_token DROP COLUMN token, ADD token_hash VARCHAR(64) UNIQUE, ADD purpose ENUM('RESET_PASSWORD','VERIFY_EMAIL')");
        execute("INSERT INTO user(id,email,username,password,role,balance,is_active,is_verified) VALUES(1,'fixture@example.test','Fixture','hash',1,0,1,1)");
        execute("INSERT INTO session(id,user_id,refresh_token_hash,family_id,start_time,end_time) VALUES(1,1,'fixture-hash','family',NOW(),DATE_ADD(NOW(),INTERVAL 1 DAY))");
        execute("INSERT INTO email_verification_token(id,user_id,token_hash,purpose,expiry_date) VALUES(1,1,'fixture-challenge','VERIFY_EMAIL',DATE_ADD(NOW(),INTERVAL 1 DAY))");
        flyway().migrate();
        assertThat(scalar("SELECT refresh_token_hash FROM session WHERE id=1 AND revoked_at IS NULL")).isEqualTo("fixture-hash");
        assertThat(scalar("SELECT purpose FROM email_verification_token WHERE id=1 AND token_hash='fixture-challenge'")).isEqualTo("VERIFY_EMAIL");
    }

    private void legacy() {
        flyway().clean();
        Flyway.configure().dataSource(url(), username(), password()).target("1").load().migrate();
    }

    private Flyway flyway() {
        return Flyway.configure().dataSource(url(), username(), password()).cleanDisabled(false).load();
    }

    private void execute(String sql) throws SQLException {
        try (var connection = DriverManager.getConnection(url(), username(), password()); var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String scalar(String sql) throws SQLException {
        try (var connection = DriverManager.getConnection(url(), username(), password()); var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
            result.next();
            return result.getString(1);
        }
    }
}
