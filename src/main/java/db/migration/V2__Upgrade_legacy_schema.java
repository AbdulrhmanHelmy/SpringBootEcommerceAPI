package db.migration;

import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class V2__Upgrade_legacy_schema extends BaseJavaMigration {
    private static final List<String> TABLES = List.of("user", "category", "product", "image", "cart", "cart_item",
            "fav_list", "coupon", "orders", "order_item", "payment", "session", "email_verification_token");
    private static final List<Reference> REFERENCES = List.of(
            new Reference("product", "category_id", "category", false),
            new Reference("image", "product_id", "product", false),
            new Reference("cart", "user_id", "user", false),
            new Reference("cart_item", "cart_id", "cart", false),
            new Reference("cart_item", "product_id", "product", false),
            new Reference("fav_list", "user_id", "user", false),
            new Reference("fav_list_products", "fav_list_id", "fav_list", false),
            new Reference("fav_list_products", "products_id", "product", false),
            new Reference("orders", "user_id", "user", false),
            new Reference("orders", "coupon_id", "coupon", true),
            new Reference("order_item", "order_id", "orders", false),
            new Reference("order_item", "product_id", "product", false),
            new Reference("payment", "user_id", "user", false),
            new Reference("payment", "order_id", "orders", false),
            new Reference("session", "user_id", "user", false),
            new Reference("email_verification_token", "user_id", "user", false));
    private static final Map<String, List<String>> MONETARY_FIELDS = Map.of(
            "user", List.of("balance"), "product", List.of("price"), "coupon", List.of("discount_value", "min_order_value"),
            "orders", List.of("total_amount"), "order_item", List.of("price"), "payment", List.of("amount"));
    private static final List<String> VERSIONED = List.of("user", "product", "cart", "fav_list", "coupon", "orders");

    @Override
    public boolean canExecuteInTransaction() {
        return false;
    }

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        preflight(connection);
        removeForeignKeys(connection);
        addAuthenticationColumns(connection);
        convertEnum(connection, "user", "role", "0", "ADMIN", "1", "USER");
        convertEnum(connection, "coupon", "discount_type", "0", "FIXED", "1", "PERCENTAGE");
        convertEnum(connection, "orders", "order_status", "0", "NEW", "1", "PROCESSING", "2", "SHIPPED",
                "3", "DELIVERED", "4", "CANCELED");
        for (var entry : MONETARY_FIELDS.entrySet()) {
            for (String column : entry.getValue()) {
                execute(connection, "UPDATE " + entry.getKey() + " SET " + column + "=ROUND(CAST(" + column
                        + " AS DECIMAL(30,10)),2)");
                execute(connection, "ALTER TABLE " + entry.getKey() + " MODIFY " + column + " DECIMAL(19,2) NOT NULL");
            }
        }
        addSnapshots(connection);
        addAuditing(connection);
        addConstraints(connection);
        addIndexes(connection);
        for (Reference reference : REFERENCES) {
            execute(connection, "ALTER TABLE " + reference.table() + " ADD CONSTRAINT fk_v2_" + reference.table()
                    + "_" + reference.column() + " FOREIGN KEY (" + reference.column() + ") REFERENCES " + reference.target() + "(id)");
        }
    }

    private void preflight(Connection connection) throws SQLException {
        Set<String> allowed = new java.util.HashSet<>(TABLES);
        allowed.add("fav_list_products");
        allowed.add("flyway_schema_history");
        for (String table : strings(connection, "SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE'")) {
            if (!allowed.contains(table)) {
                throw new FlywayException("Unsupported table in ecommerce schema: " + table);
            }
        }
        for (String table : TABLES) {
            ensureColumn(connection, table, "id");
        }
        for (Reference reference : REFERENCES) {
            ensureColumn(connection, reference.table(), reference.column());
            requireZero(connection, reference.table() + "." + reference.column() + " missing parent",
                    "SELECT COUNT(*) FROM " + reference.table() + " child LEFT JOIN " + reference.target()
                            + " parent ON child." + reference.column() + "=parent.id WHERE "
                            + (reference.nullable() ? "child." + reference.column() + " IS NOT NULL AND " : "")
                            + "parent.id IS NULL");
        }
        requireZero(connection, "unexpected foreign key", """
                SELECT COUNT(*) FROM information_schema.key_column_usage
                WHERE referenced_table_name IS NOT NULL
                  AND ((table_schema=DATABASE() AND referenced_table_schema<>DATABASE())
                      OR (referenced_table_schema=DATABASE() AND table_schema<>DATABASE()))
                """);
        for (var entry : MONETARY_FIELDS.entrySet()) {
            for (String column : entry.getValue()) {
                requireZero(connection, entry.getKey() + "." + column + " invalid monetary value",
                        "SELECT COUNT(*) FROM " + entry.getKey() + " WHERE " + column
                                + " IS NULL OR " + column + "<0 OR " + column + ">=99999999999999999.995");
            }
        }
        checkRows(connection, "user", "email IS NULL OR TRIM(email)='' OR CHAR_LENGTH(email)>254 OR CHAR_LENGTH(email)<>CHAR_LENGTH(TRIM(email)) OR password IS NULL OR password='' OR is_active IS NULL OR is_verified IS NULL OR role IS NULL OR CAST(role AS CHAR) NOT IN ('0','1','ADMIN','USER')");
        checkRows(connection, "category", "name IS NULL OR TRIM(name)=''");
        checkRows(connection, "product", "name IS NULL OR TRIM(name)='' OR stock IS NULL OR stock<0 OR currency IS NULL OR NOT REGEXP_LIKE(currency,'^[A-Z]{3}$','c') OR is_available IS NULL");
        checkRows(connection, "image", "url IS NULL OR pubid IS NULL");
        checkRows(connection, "cart_item", "quantity IS NULL OR quantity<=0");
        checkRows(connection, "order_item", "quantity<=0");
        checkRows(connection, "coupon", "code IS NULL OR TRIM(code)='' OR discount_type IS NULL OR CAST(discount_type AS CHAR) NOT IN ('0','1','FIXED','PERCENTAGE') OR discount_value<=0 OR (CAST(discount_type AS CHAR) IN ('1','PERCENTAGE') AND discount_value>100) OR expiry_date IS NULL OR max_usage IS NULL OR max_usage<=0 OR used_count IS NULL OR used_count<0 OR used_count>max_usage");
        checkRows(connection, "orders", "order_status IS NULL OR CAST(order_status AS CHAR) NOT IN ('0','1','2','3','4','NEW','PROCESSING','SHIPPED','DELIVERED','CANCELED')");
        checkRows(connection, "payment", "date IS NULL OR status IS NULL");
        checkRows(connection, "session", "start_time IS NULL OR end_time IS NULL OR end_time<=start_time");
        checkRows(connection, "email_verification_token", "expiry_date IS NULL");
        duplicates(connection, "user", "LOWER(email)");
        duplicates(connection, "category", "name");
        duplicates(connection, "coupon", "UPPER(TRIM(code))");
        duplicates(connection, "cart", "user_id");
        duplicates(connection, "fav_list", "user_id");
        duplicates(connection, "cart_item", "cart_id, product_id");
        duplicates(connection, "fav_list_products", "fav_list_id, products_id");
        duplicates(connection, "payment", "order_id");
        duplicates(connection, "email_verification_token", "user_id");
        if (hasColumn(connection, "session", "refresh_token_hash")) {
            requireZero(connection, "duplicate refresh token hashes", "SELECT COUNT(*) FROM (SELECT refresh_token_hash FROM session WHERE refresh_token_hash IS NOT NULL GROUP BY refresh_token_hash HAVING COUNT(*)>1) duplicated");
        }
        if (hasColumn(connection, "email_verification_token", "token_hash")) {
            requireZero(connection, "duplicate verification token hashes", "SELECT COUNT(*) FROM (SELECT token_hash FROM email_verification_token WHERE token_hash IS NOT NULL GROUP BY token_hash HAVING COUNT(*)>1) duplicated");
        }
        requireZero(connection, "mixed-currency legacy orders", """
                SELECT COUNT(*) FROM (
                    SELECT i.order_id FROM order_item i JOIN product p ON p.id=i.product_id
                    GROUP BY i.order_id HAVING COUNT(DISTINCT p.currency)>1
                ) invalid_orders
                """);
        requireZero(connection, "inconsistent legacy payment ownership or amount", """
                SELECT COUNT(*) FROM payment p JOIN orders o ON o.id=p.order_id
                WHERE p.user_id<>o.user_id OR ROUND(CAST(p.amount AS DECIMAL(30,10)),2)
                    <>ROUND(CAST(o.total_amount AS DECIMAL(30,10)),2)
                """);
    }

    private void removeForeignKeys(Connection connection) throws SQLException {
        List<String> drops = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("""
                 SELECT table_name, constraint_name, column_name, referenced_table_name, referenced_column_name
                 FROM information_schema.key_column_usage
                 WHERE table_schema=DATABASE() AND referenced_table_name IS NOT NULL
                 """)) {
            while (rows.next()) {
                String table = rows.getString(1);
                String name = rows.getString(2);
                String column = rows.getString(3);
                String target = rows.getString(4);
                if (!"id".equals(rows.getString(5)) || REFERENCES.stream().noneMatch(reference ->
                        reference.table().equals(table) && reference.column().equals(column) && reference.target().equals(target))) {
                    throw new FlywayException("Unexpected legacy foreign key on " + table + "." + column);
                }
                drops.add("ALTER TABLE " + table + " DROP FOREIGN KEY " + quote(name));
            }
        }
        for (String sql : drops) {
            execute(connection, sql);
        }
    }

    private void addAuthenticationColumns(Connection connection) throws SQLException {
        addColumn(connection, "session", "refresh_token_hash", "VARCHAR(64)");
        addColumn(connection, "session", "family_id", "VARCHAR(255)");
        addColumn(connection, "session", "revoked_at", "DATETIME(6)");
        addColumn(connection, "email_verification_token", "token_hash", "VARCHAR(64)");
        addColumn(connection, "email_verification_token", "purpose", "ENUM('RESET_PASSWORD','VERIFY_EMAIL')");
        execute(connection, "UPDATE session SET revoked_at=UTC_TIMESTAMP(6) WHERE family_id IS NULL AND revoked_at IS NULL");
        if (hasColumn(connection, "session", "token")) {
            execute(connection, "ALTER TABLE session DROP COLUMN token");
        }
        if (hasColumn(connection, "email_verification_token", "token")) {
            execute(connection, "ALTER TABLE email_verification_token DROP COLUMN token");
        }
    }

    private void convertEnum(Connection connection, String table, String column, String... pairs) throws SQLException {
        List<String> checks = strings(connection, "SELECT tc.constraint_name FROM information_schema.table_constraints tc "
                + "JOIN information_schema.check_constraints cc ON cc.constraint_schema=tc.constraint_schema AND cc.constraint_name=tc.constraint_name "
                + "WHERE tc.table_schema=DATABASE() AND tc.table_name='" + table + "' AND tc.constraint_type='CHECK' "
                + "AND cc.check_clause LIKE '%" + column + "%'");
        for (String check : checks) {
            execute(connection, "ALTER TABLE " + table + " DROP CHECK " + quote(check));
        }
        execute(connection, "ALTER TABLE " + table + " MODIFY " + column + " VARCHAR(32)");
        StringBuilder mapping = new StringBuilder("UPDATE ").append(table).append(" SET ").append(column)
                .append("=CASE ").append(column);
        List<String> values = new ArrayList<>();
        for (int index = 0; index < pairs.length; index += 2) {
            mapping.append(" WHEN '").append(pairs[index]).append("' THEN '").append(pairs[index + 1]).append("'");
            values.add("'" + pairs[index + 1] + "'");
        }
        execute(connection, mapping.append(" ELSE ").append(column).append(" END").toString());
        execute(connection, "ALTER TABLE " + table + " MODIFY " + column + " ENUM(" + String.join(",", values) + ") NOT NULL");
    }

    private void addSnapshots(Connection connection) throws SQLException {
        execute(connection, "ALTER TABLE order_item ADD product_name VARCHAR(255), ADD product_currency VARCHAR(3)");
        execute(connection, "UPDATE order_item i JOIN product p ON p.id=i.product_id SET i.product_name=p.name,i.product_currency=p.currency");
        execute(connection, "ALTER TABLE order_item MODIFY product_name VARCHAR(255) NOT NULL, MODIFY product_currency VARCHAR(3) NOT NULL");
        execute(connection, "ALTER TABLE orders ADD currency VARCHAR(3), ADD discount_amount DECIMAL(19,2), ADD coupon_code_snapshot VARCHAR(255), ADD coupon_discount_type_snapshot ENUM('FIXED','PERCENTAGE'), ADD coupon_discount_value_snapshot DECIMAL(19,2)");
        execute(connection, """
                UPDATE orders o LEFT JOIN (
                    SELECT order_id, MIN(product_currency) currency, SUM(price*quantity) subtotal
                    FROM order_item GROUP BY order_id
                ) item_totals ON item_totals.order_id=o.id LEFT JOIN coupon c ON c.id=o.coupon_id
                SET o.currency=COALESCE(item_totals.currency,'EGP'),
                    o.discount_amount=CASE WHEN c.id IS NULL THEN 0 ELSE GREATEST(0,COALESCE(item_totals.subtotal,0)-o.total_amount) END,
                    o.coupon_code_snapshot=c.code,o.coupon_discount_type_snapshot=c.discount_type,
                    o.coupon_discount_value_snapshot=c.discount_value
                """);
        execute(connection, "ALTER TABLE orders MODIFY currency VARCHAR(3) NOT NULL, MODIFY discount_amount DECIMAL(19,2) NOT NULL");
        execute(connection, "ALTER TABLE payment ADD currency VARCHAR(3)");
        execute(connection, "UPDATE payment p JOIN orders o ON o.id=p.order_id SET p.currency=o.currency");
        execute(connection, "ALTER TABLE payment MODIFY currency VARCHAR(3) NOT NULL");
    }

    private void addAuditing(Connection connection) throws SQLException {
        for (String table : TABLES) {
            execute(connection, "ALTER TABLE " + table + " ADD created_at DATETIME(6), ADD updated_at DATETIME(6)");
            String created = "session".equals(table) ? "start_time" : "payment".equals(table) ? "date" : "UTC_TIMESTAMP(6)";
            execute(connection, "UPDATE " + table + " SET created_at=" + created + ",updated_at=UTC_TIMESTAMP(6)");
            execute(connection, "ALTER TABLE " + table + " MODIFY created_at DATETIME(6) NOT NULL, MODIFY updated_at DATETIME(6) NOT NULL");
            if (VERSIONED.contains(table)) {
                execute(connection, "ALTER TABLE " + table + " ADD version BIGINT NOT NULL DEFAULT 0");
            }
        }
    }

    private void addConstraints(Connection connection) throws SQLException {
        for (Reference reference : REFERENCES) {
            if (!reference.nullable()) {
                execute(connection, "ALTER TABLE " + reference.table() + " MODIFY " + reference.column() + " BIGINT NOT NULL");
            }
        }
        execute(connection, "ALTER TABLE user MODIFY email VARCHAR(254) NOT NULL, MODIFY password VARCHAR(255) NOT NULL, MODIFY is_active BIT(1) NOT NULL, ADD CONSTRAINT ck_user_balance CHECK (balance>=0)");
        execute(connection, "ALTER TABLE category MODIFY name VARCHAR(255) NOT NULL");
        execute(connection, "ALTER TABLE product MODIFY name VARCHAR(255) NOT NULL, MODIFY currency VARCHAR(3) NOT NULL, MODIFY stock INT NOT NULL, MODIFY is_available BIT(1) NOT NULL, ADD CONSTRAINT ck_product_stock CHECK (stock>=0), ADD CONSTRAINT ck_product_price CHECK (price>=0)");
        execute(connection, "ALTER TABLE image MODIFY url VARCHAR(255) NOT NULL, MODIFY pubid VARCHAR(255) NOT NULL");
        execute(connection, "ALTER TABLE cart_item MODIFY quantity INT NOT NULL, ADD CONSTRAINT ck_cart_quantity CHECK (quantity>0)");
        execute(connection, "ALTER TABLE order_item ADD CONSTRAINT ck_order_item_quantity CHECK (quantity>0), ADD CONSTRAINT ck_order_item_price CHECK (price>=0)");
        execute(connection, "ALTER TABLE coupon MODIFY code VARCHAR(255) NOT NULL, MODIFY max_usage INT NOT NULL, MODIFY used_count INT NOT NULL, MODIFY expiry_date DATE NOT NULL, ADD CONSTRAINT ck_coupon_value CHECK (discount_value>0 AND (discount_type<>'PERCENTAGE' OR discount_value<=100) AND min_order_value>=0), ADD CONSTRAINT ck_coupon_usage CHECK (used_count>=0 AND max_usage>0 AND used_count<=max_usage)");
        execute(connection, "ALTER TABLE orders ADD CONSTRAINT ck_order_amount CHECK (total_amount>=0 AND discount_amount>=0)");
        execute(connection, "ALTER TABLE payment MODIFY date DATETIME(6) NOT NULL, MODIFY status ENUM('FAILED','PAID','PENDING','REFUNDED') NOT NULL, ADD CONSTRAINT ck_payment_amount CHECK (amount>=0)");
        execute(connection, "ALTER TABLE session MODIFY start_time DATETIME(6) NOT NULL, MODIFY end_time DATETIME(6) NOT NULL, ADD CONSTRAINT ck_session_dates CHECK (end_time>start_time)");
        execute(connection, "ALTER TABLE email_verification_token MODIFY expiry_date DATETIME(6) NOT NULL");
        for (String index : strings(connection, """
                SELECT index_name FROM information_schema.statistics
                WHERE table_schema=DATABASE() AND table_name='fav_list_products' AND non_unique=0
                GROUP BY index_name HAVING COUNT(*)=1 AND MAX(column_name)='products_id'
                """)) {
            execute(connection, "ALTER TABLE fav_list_products DROP INDEX " + quote(index));
        }
        unique(connection, "user", "email", "uk_v2_user_email");
        unique(connection, "category", "name", "uk_v2_category_name");
        unique(connection, "coupon", "code", "uk_v2_coupon_code");
        unique(connection, "cart", "user_id", "uk_v2_cart_user");
        unique(connection, "cart_item", "cart_id,product_id", "uk_v2_cart_product");
        unique(connection, "fav_list", "user_id", "uk_v2_wishlist_user");
        unique(connection, "fav_list_products", "fav_list_id,products_id", "uk_v2_wishlist_product");
        unique(connection, "payment", "order_id", "uk_v2_payment_order");
        unique(connection, "session", "refresh_token_hash", "uk_v2_session_hash");
        unique(connection, "email_verification_token", "user_id", "uk_v2_verification_user");
        unique(connection, "email_verification_token", "token_hash", "uk_v2_verification_hash");
    }

    private void addIndexes(Connection connection) throws SQLException {
        execute(connection, "CREATE INDEX ix_v2_product_category_id ON product(category_id,id)");
        execute(connection, "CREATE INDEX ix_v2_order_user_id ON orders(user_id,id)");
        execute(connection, "CREATE INDEX ix_v2_order_status_id ON orders(order_status,id)");
        execute(connection, "CREATE INDEX ix_v2_session_family_revoked ON session(family_id,revoked_at)");
        execute(connection, "CREATE INDEX ix_v2_session_user_revoked ON session(user_id,revoked_at)");
        execute(connection, "CREATE INDEX ix_v2_session_end ON session(end_time)");
        execute(connection, "CREATE INDEX ix_v2_verification_expiry ON email_verification_token(expiry_date)");
        execute(connection, "CREATE INDEX ix_v2_payment_status_date ON payment(status,date)");
    }

    private void unique(Connection connection, String table, String columns, String name) throws SQLException {
        List<String> indexes = strings(connection, "SELECT GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') "
                + "FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='" + table
                + "' AND non_unique=0 GROUP BY index_name");
        if (!indexes.contains(columns)) {
            execute(connection, "ALTER TABLE " + table + " ADD CONSTRAINT " + name + " UNIQUE (" + columns + ")");
        }
    }

    private void addColumn(Connection connection, String table, String column, String definition) throws SQLException {
        if (!hasColumn(connection, table, column)) {
            execute(connection, "ALTER TABLE " + table + " ADD " + column + " " + definition);
        }
    }

    private boolean hasColumn(Connection connection, String table, String column) throws SQLException {
        return !strings(connection, "SELECT column_name FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='"
                + table + "' AND column_name='" + column + "'").isEmpty();
    }

    private void ensureColumn(Connection connection, String table, String column) throws SQLException {
        if (!hasColumn(connection, table, column)) {
            throw new FlywayException("Unsupported legacy schema: missing " + table + "." + column);
        }
    }

    private void checkRows(Connection connection, String table, String where) throws SQLException {
        requireZero(connection, table + " contains invalid required values", "SELECT COUNT(*) FROM " + table + " WHERE " + where);
    }

    private void duplicates(Connection connection, String table, String columns) throws SQLException {
        requireZero(connection, "duplicate " + table + " keys", "SELECT COUNT(*) FROM (SELECT " + columns
                + " FROM " + table + " GROUP BY " + columns + " HAVING COUNT(*)>1) duplicated");
    }

    private void requireZero(Connection connection, String description, String sql) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            result.next();
            long count = result.getLong(1);
            if (count != 0) {
                throw new FlywayException("Legacy preflight failed: " + description + " (" + count + " records)");
            }
        }
    }

    private List<String> strings(Connection connection, String sql) throws SQLException {
        List<String> values = new ArrayList<>();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                values.add(rows.getString(1));
            }
        }
        return values;
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String quote(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

    private record Reference(String table, String column, String target, boolean nullable) {
    }
}
