package me.refrizor.vanish;

import me.refrizor.db.DatabaseManager;
import me.refrizor.db.DatabaseMigrator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;

import static me.refrizor.vanish.VanishService.Transition.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(15)
class VanishServiceTest {
  @TempDir Path directory;
  private final Logger logger = Logger.getLogger("vanish-test");

  @Test
  void persistsStateAndFlagsAcrossRestarts() throws Exception {
    UUID playerId = UUID.randomUUID();
    VanishedPlayerRecord expected;
    try (var database = database()) {
      registerStaff(database, playerId);
      var service = service(database);
      assertFalse(service.isVanished(playerId));
      assertEquals(VANISHED, service.vanish(playerId, 3L).join());
      var initial = service.find(playerId).orElseThrow();
      assertEquals(3L, initial.flags());
      assertEquals(ALREADY_VANISHED, service.vanish(playerId, 99L).join());
      assertEquals(initial, service.find(playerId).orElseThrow());
      assertTrue(service.setFlags(playerId, 1L << 40).join());
      expected = service.find(playerId).orElseThrow();
      assertEquals(initial.createdAtMs(), expected.createdAtMs());
      assertEquals(1L << 40, expected.flags());
      assertEquals(1, service.getVanishedPlayers().size());
    }
    try (var database = database()) {
      var service = service(database);
      assertEquals(expected, service.find(playerId).orElseThrow());
      assertEquals(UNVANISHED, service.unvanish(playerId).join());
      assertEquals(ALREADY_VISIBLE, service.unvanish(playerId).join());
      assertFalse(service.setFlags(playerId, 3L).join());
      assertFalse(service.isVanished(playerId));
    }
    try (var database = database()) {
      assertTrue(service(database).getVanishedPlayers().isEmpty());
    }
  }

  @Test
  void requiresStaffRegistrationAndSerializesRapidToggles() throws Exception {
    UUID playerId = UUID.randomUUID();
    try (var database = database()) {
      var service = service(database);
      assertEquals(NOT_REGISTERED, service.toggle(playerId).join());
      assertFalse(service.isVanished(playerId));

      registerStaff(database, playerId);
      var first = service.toggle(playerId);
      var second = service.toggle(playerId);
      var third = service.toggle(playerId);
      assertEquals(VANISHED, first.join());
      assertEquals(UNVANISHED, second.join());
      assertEquals(VANISHED, third.join());
      assertTrue(service.isVanished(playerId));
      assertTrue(service(database).isVanished(playerId));
    }
  }

  @Test
  void failedWritesDoNotPublishUncommittedStateAndCanBeRetried() throws Exception {
    UUID playerId = UUID.randomUUID();
    try (var database = database()) {
      registerStaff(database, playerId);
      var service = service(database);
      execute(database, """
          CREATE TRIGGER reject_vanish BEFORE INSERT ON vanished_players
          BEGIN SELECT RAISE(ABORT, 'insert failed'); END
          """);
      assertInstanceOf(SQLException.class,
          assertThrows(CompletionException.class, () -> service.toggle(playerId).join()).getCause());
      assertFalse(service.isVanished(playerId));
      execute(database, "DROP TRIGGER reject_vanish");
      assertEquals(VANISHED, service.toggle(playerId).join());

      execute(database, """
          CREATE TRIGGER reject_update BEFORE UPDATE ON vanished_players
          BEGIN SELECT RAISE(ABORT, 'update failed'); END
          """);
      var previous = service.find(playerId).orElseThrow();
      assertThrows(CompletionException.class, () -> service.setFlags(playerId, 7L).join());
      assertEquals(previous, service.find(playerId).orElseThrow());
      execute(database, "DROP TRIGGER reject_update");

      execute(database, """
          CREATE TRIGGER reject_unvanish BEFORE DELETE ON vanished_players
          BEGIN SELECT RAISE(ABORT, 'delete failed'); END
          """);
      assertThrows(CompletionException.class, () -> service.unvanish(playerId).join());
      assertEquals(previous, service.find(playerId).orElseThrow());
      assertEquals(previous, service(database).find(playerId).orElseThrow());
      execute(database, "DROP TRIGGER reject_unvanish");
      assertEquals(UNVANISHED, service.toggle(playerId).join());
    }
  }

  private DatabaseManager database() throws SQLException {
    var database = new DatabaseManager(directory.resolve("vanish.db"), logger);
    new DatabaseMigrator(database, logger).migrate();
    return database;
  }

  private VanishService service(DatabaseManager database) throws SQLException {
    return new VanishService(new VanishedPlayerRepository(database));
  }

  private void registerStaff(DatabaseManager database, UUID playerId) throws SQLException {
    try (var connection = database.getConnection();
        var statement = connection.prepareStatement("""
            INSERT INTO staff_players (mojang_id, mojang_username, role, added_at_ms)
            VALUES (?, 'StaffMember', 'staff', 1000)
            """)) {
      statement.setString(1, playerId.toString());
      statement.executeUpdate();
    }
  }

  private void execute(DatabaseManager database, String sql) throws SQLException {
    try (var connection = database.getConnection();
        var statement = connection.createStatement()) {
      statement.executeUpdate(sql);
    }
  }
}
