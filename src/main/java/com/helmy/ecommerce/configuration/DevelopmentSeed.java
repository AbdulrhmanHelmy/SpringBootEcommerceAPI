package com.helmy.ecommerce.configuration;

import com.helmy.ecommerce.auth.PasswordPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@Profile("dev")
@ConditionalOnProperty(name = "ecommerce.seed.enabled", havingValue = "true")
public class DevelopmentSeed implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final String database;
    private final String adminPassword;
    private final String customerPassword;

    public DevelopmentSeed(JdbcTemplate jdbc, PasswordEncoder passwords,
                           @Value("${ecommerce.seed.database-name:ecommerce_dev}") String database,
                           @Value("${ecommerce.seed.admin-password:}") String adminPassword,
                           @Value("${ecommerce.seed.customer-password:}") String customerPassword) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.database = database;
        this.adminPassword = adminPassword;
        this.customerPassword = customerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (!database.matches("ecommerce_(dev|[a-z0-9_]+_test)")
                || !database.equals(jdbc.queryForObject("SELECT DATABASE()", String.class))) {
            throw new IllegalStateException("Seed data requires a dedicated development database");
        }
        PasswordPolicy.validate(adminPassword);
        PasswordPolicy.validate(customerPassword);
        if (adminPassword.equals(customerPassword)) {
            throw new IllegalArgumentException("Development accounts require distinct passwords");
        }
        seedUser("demo.admin@example.test", "Demo administrator", adminPassword, "ADMIN");
        seedUser("demo.customer@example.test", "Demo customer", customerPassword, "USER");

        if (jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE name=?", Long.class, "Demo Books") == 0) {
            jdbc.update("INSERT INTO category(name,description,created_at,updated_at) VALUES(?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                    "Demo Books", "Development sample catalog");
        }
        Long categoryId = jdbc.queryForObject("SELECT id FROM category WHERE name=?", Long.class, "Demo Books");
        seedProduct(categoryId, "DEMO-BOOK-001", "demo-book", "Backend engineering handbook", "75.00", 20);
        seedProduct(categoryId, "DEMO-BOOK-002", "demo-notebook", "Engineering notebook", "25.00", 30);
    }

    private void seedUser(String email, String name, String password, String role) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM user WHERE email=?", Long.class, email) == 0) {
            jdbc.update("""
                    INSERT INTO user(email,username,password,role,balance,is_active,is_verified,created_at,updated_at)
                    VALUES(?,?,?,?,0,1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, email, name, passwords.encode(password), role);
        }
    }

    private void seedProduct(Long categoryId, String sku, String slug, String name, String price, int stock) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE sku=?", Long.class, sku) == 0) {
            jdbc.update("""
                    INSERT INTO product(category_id,sku,slug,name,description,stock,price,currency,is_available,created_at,updated_at)
                    VALUES(?,?,?,?,?,?,?,'EGP',1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, categoryId, sku, slug, name, "Development fixture", stock, new BigDecimal(price));
            Long productId = jdbc.queryForObject("SELECT id FROM product WHERE sku=?", Long.class, sku);
            jdbc.update("""
                    INSERT INTO inventory_movement(product_id,quantity_delta,stock_after,reason,created_at,updated_at)
                    VALUES(?,?,?,'INITIAL',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, productId, stock, stock);
        }
    }
}
