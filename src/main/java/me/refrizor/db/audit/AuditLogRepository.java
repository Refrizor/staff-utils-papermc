package me.refrizor.db.audit;

import me.refrizor.db.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class AuditLogRepository {
  private final DatabaseManager databaseManager;

  public AuditLogRepository(DatabaseManager databaseManager) {
    this.databaseManager = databaseManager;
  }

  public CompletableFuture<List<AuditEntry>> getAuditLogs() {
    return CompletableFuture.supplyAsync(
        () -> {
          try (Connection connection = databaseManager.getConnection()) {
            PreparedStatement statement =
                connection.prepareStatement("SELECT * FROM audit_logs LIMIT 100");

            ResultSet rs = statement.executeQuery();
            List<AuditEntry> logs = new ArrayList<>();
            while (rs.next()) {
              logs.add(AuditLogMapper.map(rs));
            }
            return logs;
          } catch (SQLException e) {
            throw new RuntimeException(e);
          }
        },
        databaseManager.getExecutor());
  }

  public CompletableFuture<AuditEntry> getAuditLogEntry(UUID id) {
    return CompletableFuture.supplyAsync(
        () -> {
          try (Connection connection = databaseManager.getConnection()) {
            PreparedStatement statement =
                connection.prepareStatement("SELECT * FROM audit_logs WHERE id = ?");
            statement.setObject(1, id);
            ResultSet rs = statement.executeQuery();
            AuditEntry entry = null;
            if (rs.next()) {
              entry = AuditLogMapper.map(rs);
            }
            return entry;
          } catch (SQLException e) {
            throw new RuntimeException(e);
          }
        },
        databaseManager.getExecutor());
  }
}
