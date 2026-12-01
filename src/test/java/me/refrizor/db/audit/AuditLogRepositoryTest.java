package me.refrizor.db.audit;

import me.refrizor.db.DatabaseManager;
import me.refrizor.db.migration.DatabaseMigrator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import static org.junit.jupiter.api.Assertions.*;

class AuditLogRepositoryTest {
  @TempDir Path directory;

  @Test void persistsStableIdsAndReturnsNewestFirstWithoutSeedData() throws Exception {
    var logger = Logger.getLogger("test");
    try (var database = new DatabaseManager(directory.resolve("audit.db"), logger)) {
      database.initialize();
      var migrator = new DatabaseMigrator(database, logger);
      migrator.migrate();
      migrator.migrate();
      var repository = new AuditLogRepository(database);
      assertTrue(repository.getAuditLogs().join().isEmpty());
      var actor = UUID.randomUUID();
      var first = repository.record(new AuditEntryInput(actor, "fly", null, "SUCCEEDED", null, null, "100")).join();
      var second = repository.record(new AuditEntryInput(actor, "staff list", "world", "FAILED", "failure", "actor", "200")).join();
      assertEquals(first.getId(), repository.getAuditLogEntry(first.getId()).join().getId());
      assertEquals(actor, repository.getAuditLogEntry(first.getId()).join().getSubjectActorId());
      assertNull(repository.getAuditLogEntry(first.getId()).join().getWorldName());
      assertNull(repository.getAuditLogEntry(UUID.randomUUID()).join());
      var logs = repository.getAuditLogs().join();
      assertEquals(second.getId(), logs.getFirst().getId());
      assertEquals(2, logs.size());
      try (var connection = database.getConnection(); var statement = connection.createStatement();
          var result = statement.executeQuery("SELECT COUNT(*) FROM staff_players")) {
        assertTrue(result.next());
        assertEquals(0, result.getInt(1));
      }
    }
  }
}
