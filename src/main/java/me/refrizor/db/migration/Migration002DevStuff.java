package me.refrizor.db.migration;

import java.sql.*;
import java.util.UUID;

public class Migration002DevStuff implements Migration {

  @Override
  public int version() {
    return 2;
  }

  @Override
  public String name() {
    return "dev_stuff";
  }

  @Override
  public void apply(Connection connection) throws SQLException {
    final UUID refrizorId = UUID.randomUUID();

    try (PreparedStatement staffStatement =
            connection.prepareStatement(
                """
          INSERT INTO staff_players (
            mojang_id,
            mojang_username,
            role,
            added_at_ms,
            added_by_mojang_id
          ) VALUES (?, ?, ?, ?, ?)
          """);
        PreparedStatement auditStatement =
            connection.prepareStatement(
                """
          INSERT INTO audit_logs (
            id,
            subjectActorId,
            action,
            worldName,
            result,
            reason,
            metadata,
            createdAtMs
          ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
          """)) {
      staffStatement.setString(1, refrizorId.toString());
      staffStatement.setString(2, "Test");
      staffStatement.setString(3, "admin");
      staffStatement.setLong(4, System.currentTimeMillis());
      staffStatement.setNull(5, Types.VARCHAR);

      staffStatement.executeUpdate();

      auditStatement.setString(1, UUID.randomUUID().toString());
      auditStatement.setString(2, refrizorId.toString());
      auditStatement.setString(3, "/fly");
      auditStatement.setString(4, "world");
      auditStatement.setString(5, "allow");
      auditStatement.setString(6, null);
      auditStatement.setString(7, null);
      auditStatement.setString(8, String.valueOf(System.currentTimeMillis()));

      auditStatement.executeUpdate();
    }
  }
}
