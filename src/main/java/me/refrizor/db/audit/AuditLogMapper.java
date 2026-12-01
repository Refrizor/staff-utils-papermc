package me.refrizor.db.audit;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public class AuditLogMapper {
  public static AuditEntry map(ResultSet rs) throws SQLException {
    return new AuditEntry(
        UUID.fromString(rs.getString("id")),
        UUID.fromString(rs.getString("subjectActorId")),
        rs.getString("action"),
        rs.getString("worldName"),
        rs.getString("result"),
        rs.getString("reason"),
        rs.getString("metadata"),
        rs.getString("createdAtMs"));
  }
}
