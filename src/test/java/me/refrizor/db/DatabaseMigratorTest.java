package me.refrizor.db;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseMigratorTest {
  @TempDir Path directory;
  private final Logger logger = Logger.getLogger("migration-test");

  private DatabaseManager database(String name) {
    return new DatabaseManager(directory.resolve(name + ".db"), logger);
  }

  @TestFactory Stream<DynamicTest> upgradesEveryRegisteredVersionAndMatchesFreshSchema() {
    var migrations = DatabaseMigrator.registeredMigrations().stream()
        .sorted(Comparator.comparingInt(Migration::version)).toList();
    return IntStream.rangeClosed(0, migrations.size()).mapToObj(prefix ->
        DynamicTest.dynamicTest("upgrade after " + prefix + " migrations", () -> {
          try (var fresh = database("fresh-" + prefix); var upgraded = database("upgrade-" + prefix)) {
            new DatabaseMigrator(fresh, logger).migrate();
            new DatabaseMigrator(upgraded, logger, migrations.subList(0, prefix)).migrate();
            // A table unknown to migrations verifies that upgrades preserve existing rows.
            try (var connection = upgraded.getConnection()) {
              execute(connection, "CREATE TABLE migration_test_sentinel (value TEXT NOT NULL)");
              execute(connection, "INSERT INTO migration_test_sentinel VALUES ('keep me')");
            }
            new DatabaseMigrator(upgraded, logger).migrate();
            try (var connection = upgraded.getConnection()) {
              assertEquals("keep me", scalar(connection, "SELECT value FROM migration_test_sentinel"));
              execute(connection, "DROP TABLE migration_test_sentinel");
            }
            assertEquals(schema(fresh), schema(upgraded));
            assertEquals(history(fresh), history(upgraded));
            var before = history(upgraded);
            new DatabaseMigrator(upgraded, logger).migrate();
            assertEquals(before, history(upgraded));
            assertEquals(migrations.stream().map(m -> m.version() + ":" + m.name()).toList(), before);
            try (var connection = upgraded.getConnection()) {
              assertEquals("ok", scalar(connection, "PRAGMA integrity_check"));
              try (var statement = connection.createStatement(); var rows = statement.executeQuery("PRAGMA foreign_key_check")) {
                assertFalse(rows.next(), "Migration left broken foreign keys");
              }
            }
          }
        }));
  }

  @Test void allMigrationClassesAreRegistered() throws Exception {
    // Gradle runs these tests against the compiled classes directory; no extra scanning library needed.
    var resource = Migration.class.getClassLoader().getResource("me/refrizor/db/migrations");
    assertNotNull(resource);
    var discovered = new java.util.HashSet<Class<?>>();
    try (var paths = Files.walk(Path.of(resource.toURI()))) {
      for (var path : paths.filter(p -> p.toString().endsWith(".class")).toList()) {
        String relative = Path.of(resource.toURI()).relativize(path).toString()
            .replace('\\', '.').replace('/', '.').replaceAll("\\.class$", "");
        var type = Class.forName("me.refrizor.db.migrations." + relative);
        if (Migration.class.isAssignableFrom(type) && !type.isInterface()
            && !java.lang.reflect.Modifier.isAbstract(type.getModifiers())) discovered.add(type);
      }
    }
    assertFalse(discovered.isEmpty());
    assertEquals(discovered, DatabaseMigrator.registeredMigrations().stream()
        .map(Object::getClass).collect(java.util.stream.Collectors.toSet()),
        "Every concrete migration must be registered in DatabaseMigrator");
  }

  @Test void sortsMigrationsAndRollsBackFailedSqlThenAllowsRetry() throws Exception {
    verifyRollback(false);
  }

  @Test void rollsBackUncheckedFailuresToo() throws Exception {
    verifyRollback(true);
  }

  private void verifyRollback(boolean unchecked) throws Exception {
    try (var database = database("rollback-" + unchecked)) {
      var first = migration(1, c -> execute(c, "CREATE TABLE retained (value TEXT)"));
      var failure = migration(2, c -> {
        execute(c, "INSERT INTO retained VALUES ('should roll back')");
        execute(c, "CREATE TABLE partial (value TEXT)");
        if (unchecked) throw new IllegalStateException("deliberate failure");
        execute(c, "INSERT INTO nonexistent_table VALUES (1)");
      });
      var later = migration(3, c -> execute(c, "CREATE TABLE later (value TEXT)"));
      var migrator = new DatabaseMigrator(database, logger, List.of(later, failure, first));
      if (unchecked) assertThrows(IllegalStateException.class, migrator::migrate);
      else assertThrows(SQLException.class, migrator::migrate);
      assertEquals(List.of("1:test_1"), history(database));
      try (var connection = database.getConnection()) {
        assertEquals("0", scalar(connection, "SELECT COUNT(*) FROM retained"));
        assertEquals("0", scalar(connection, "SELECT COUNT(*) FROM sqlite_schema WHERE name IN ('partial', 'later')"));
      }
      var fixed = migration(2, c -> execute(c, "INSERT INTO retained VALUES ('committed')"));
      new DatabaseMigrator(database, logger, List.of(later, fixed, first)).migrate();
      assertEquals(List.of("1:test_1", "2:test_2", "3:test_3"), history(database));
      try (var connection = database.getConnection()) {
        assertEquals("committed", scalar(connection, "SELECT value FROM retained"));
      }
    }
  }

  @Test void rejectsDuplicateAndInvalidVersionsBeforeRunningAnything() {
    try (var database = database("invalid")) {
      assertThrows(IllegalArgumentException.class, () -> new DatabaseMigrator(database, logger,
          List.of(migration(1, c -> {}), migration(1, c -> {}))));
      assertThrows(IllegalArgumentException.class, () -> new DatabaseMigrator(database, logger,
          List.of(migration(0, c -> {}))));
    }
  }

  private interface SqlAction { void run(Connection connection) throws SQLException; }
  private Migration migration(int version, SqlAction action) {
    return new Migration() {
      public int version() { return version; }
      public String name() { return "test_" + version; }
      public void apply(Connection connection) throws SQLException { action.run(connection); }
    };
  }

  private void execute(Connection connection, String sql) throws SQLException {
    try (var statement = connection.createStatement()) { statement.executeUpdate(sql); }
  }
  private String scalar(Connection connection, String sql) throws SQLException {
    try (var statement = connection.createStatement(); var rows = statement.executeQuery(sql)) {
      assertTrue(rows.next());
      return rows.getString(1);
    }
  }
  private List<String> history(DatabaseManager database) throws SQLException {
    try (var connection = database.getConnection(); var statement = connection.createStatement();
        var rows = statement.executeQuery("SELECT version, name FROM schema_migrations ORDER BY version")) {
      var result = new ArrayList<String>();
      while (rows.next()) result.add(rows.getInt(1) + ":" + rows.getString(2));
      return result;
    }
  }
  private List<String> schema(DatabaseManager database) throws SQLException {
    try (var connection = database.getConnection(); var statement = connection.createStatement();
        var rows = statement.executeQuery("SELECT type, name, sql FROM sqlite_schema WHERE name NOT LIKE 'sqlite_%' ORDER BY type, name")) {
      var result = new ArrayList<String>();
      while (rows.next()) result.add(rows.getString(1) + ":" + rows.getString(2) + ":" + rows.getString(3));
      return result;
    }
  }
}
