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

  public CompletableFuture<AuditEntry> record(AuditEntryInput input) {
    return CompletableFuture.supplyAsync(
        () -> {
          try (Connection connection = databaseManager.getConnection();
              PreparedStatement preparedStatement =
                  connection.prepareStatement(
                      """
            INSERT INTO audit_logs
            (id, subjectActorId, action, worldName, result, reason, metadata, createdAtMs)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """)) {
            UUID id = UUID.randomUUID();
            preparedStatement.setString(1, id.toString());
            preparedStatement.setString(2, input.subjectActorId().toString());
            preparedStatement.setString(3, input.action());
            preparedStatement.setString(4, input.worldName());
            preparedStatement.setString(5, input.result());
            preparedStatement.setString(6, input.reason());
            preparedStatement.setString(7, input.metadata());
            preparedStatement.setLong(8, Long.parseLong(input.createdAtMs()));

            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
              throw new SQLException(
                  "Expected to insert 1 audit entry, but inserted " + rowsAffected);
            }

            return new AuditEntry(
                id,
                input.subjectActorId(),
                input.action(),
                input.worldName(),
                input.result(),
                input.reason(),
                input.metadata(),
                input.createdAtMs());
          } catch (SQLException e) {
            throw new RuntimeException(e);
          }
        },
        databaseManager.getExecutor());
  }

  public CompletableFuture<AuditEntry> getAuditLogEntry(UUID id) {
    return CompletableFuture.supplyAsync(
        () -> {
          try (Connection connection = databaseManager.getConnection();
              PreparedStatement statement =
                connection.prepareStatement("SELECT * FROM audit_logs WHERE id = ?")) {
            statement.setString(1, id.toString());
            try (ResultSet rs = statement.executeQuery()) {
              return rs.next() ? AuditLogMapper.map(rs) : null;
            }
          } catch (SQLException e) {
            throw new RuntimeException(e);
          }
        },
        databaseManager.getExecutor());
  }

  public CompletableFuture<List<AuditEntry>> getAuditLogs() {
    return CompletableFuture.supplyAsync(
        () -> {
          try (Connection connection = databaseManager.getConnection();
              PreparedStatement statement =
                connection.prepareStatement("SELECT * FROM audit_logs ORDER BY createdAtMs DESC, rowid DESC LIMIT 100");
              ResultSet rs = statement.executeQuery()) {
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
}
