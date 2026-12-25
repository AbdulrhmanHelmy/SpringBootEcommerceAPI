import java.sql.DriverManager;
import org.flywaydb.core.Flyway;

class MigrateEmpty {
    public static void main(String[] args) throws Exception {
        String url = System.getenv("ECOMMERCE_DB_URL");
        String user = System.getenv("ECOMMERCE_DB_USERNAME");
        String password = System.getenv("ECOMMERCE_DB_PASSWORD");
        if (!"MIGRATE_EMPTY".equals(System.getenv("EMPTY_SCHEMA_APPROVAL"))) {
            throw new IllegalStateException("Explicit empty schema approval required");
        }
        try (var connection = DriverManager.getConnection(url, user, password);
             var statement = connection.createStatement();
             var result = statement.executeQuery("""
                     SELECT DATABASE(), VERSION(), COUNT(*) FROM information_schema.tables
                     WHERE table_schema=DATABASE()
                     """)) {
            result.next();
            if (!result.getString(1).equals(System.getenv("EXPECTED_SCHEMA"))
                    || !result.getString(2).startsWith("8.4.") || result.getInt(3) != 0) {
                throw new IllegalStateException("Expected an empty, named MySQL 8.4 schema");
            }
        }
        Flyway flyway = Flyway.configure().dataSource(url, user, password)
                .cleanDisabled(true).baselineOnMigrate(false).load();
        if (flyway.migrate().migrationsExecuted != 4) {
            throw new IllegalStateException("Expected four migrations");
        }
        flyway.validate();
    }
}
